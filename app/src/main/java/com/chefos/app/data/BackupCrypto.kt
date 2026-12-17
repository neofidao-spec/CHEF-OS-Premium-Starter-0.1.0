package com.chefos.app.data
import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned password-based AES-GCM envelope for portable database backups. */
internal object BackupCrypto {
    private const val FORMAT = "CHEF_OS_ENCRYPTED_BACKUP"
    private const val VERSION = 1
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val MIN_PASSWORD_LENGTH = 12

    fun validatePassword(password: String) {
        require(password.length >= MIN_PASSWORD_LENGTH) { "Gunakan kata sandi backup minimal 12 karakter." }
    }

    fun encrypt(plainText: String, password: String): String {
        validatePassword(password)
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return JSONObject().put("format", FORMAT).put("version", VERSION)
            .put("kdf", "PBKDF2WithHmacSHA256").put("iterations", ITERATIONS)
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            .put("ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP)).toString()
    }

    /** Accept old plaintext backups for migration; all new exports are encrypted. */
    fun decryptOrLegacy(encoded: String, password: String): String {
        val envelope = runCatching { JSONObject(encoded) }.getOrNull() ?: return encoded
        if (envelope.optString("format") != FORMAT) return encoded
        validatePassword(password)
        require(envelope.optInt("version") == VERSION) { "Versi enkripsi backup tidak didukung." }
        require(envelope.optString("kdf") == "PBKDF2WithHmacSHA256" && envelope.optInt("iterations") == ITERATIONS) {
            "Parameter enkripsi backup tidak valid."
        }
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)
        require(salt.size == SALT_BYTES && iv.size == IV_BYTES && ciphertext.isNotEmpty()) { "Struktur file backup tidak valid." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        return try {
            cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        } catch (_: AEADBadTagException) {
            throw IllegalArgumentException("Kata sandi salah atau file backup telah diubah.")
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
