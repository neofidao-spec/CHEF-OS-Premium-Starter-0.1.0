package com.chefos.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Protects a random SQLCipher passphrase with a non-exportable Android Keystore AES key.
 *
 * Callers must classify an existing database before allowing key creation for it. A missing
 * wrapped key alongside an existing database is treated as a recovery error by default.
 */
internal class DatabaseKeyStore(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
    private val preferencesName: String = DEFAULT_PREFERENCES
) {
    @Synchronized
    fun getOrCreatePassphrase(
        context: Context,
        databaseFile: File = context.getDatabasePath(ChefDatabase.NAME),
        existingDatabaseIsVerifiedPlaintext: Boolean = false
    ): ByteArray {
        val appContext = context.applicationContext
        val preferences = appContext.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
        val wrapped = preferences.getString(KEY_WRAPPED, null)
        val ivEncoded = preferences.getString(KEY_IV, null)
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

        if (wrapped == null && ivEncoded == null) {
            check(!keyStore.containsAlias(keyAlias)) {
                "Kunci database ada tetapi metadata kunci tidak tersedia. Pemulihan diperlukan."
            }
            check(!databaseFile.exists() || existingDatabaseIsVerifiedPlaintext) {
                "Database sudah ada tetapi kunci tidak tersedia. Database tidak akan ditimpa."
            }
            return createAndPersist(appContext, preferences, keyStore)
        }

        check(!wrapped.isNullOrBlank() && !ivEncoded.isNullOrBlank()) {
            "Metadata kunci database tidak lengkap. Pemulihan diperlukan."
        }
        check(keyStore.containsAlias(keyAlias)) {
            "Kunci Android Keystore tidak tersedia. Database tidak akan dibuat ulang."
        }

        val iv = runCatching { Base64.decode(ivEncoded, Base64.NO_WRAP) }
            .getOrElse { throw IllegalStateException("Metadata kunci database rusak.", it) }
        val ciphertext = runCatching { Base64.decode(wrapped, Base64.NO_WRAP) }
            .getOrElse { throw IllegalStateException("Metadata kunci database rusak.", it) }
        check(iv.size == GCM_IV_BYTES && ciphertext.size == PASSPHRASE_BYTES + GCM_TAG_BYTES) {
            "Metadata kunci database tidak valid."
        }

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, keyStore.getKey(keyAlias, null) as SecretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext).also {
                check(it.size == PASSPHRASE_BYTES) { "Panjang kunci database tidak valid." }
            }
        } catch (error: Exception) {
            throw IllegalStateException("Kunci database tidak dapat dibuka. Database tetap dipertahankan.", error)
        }
    }

    private fun createAndPersist(
        context: Context,
        preferences: android.content.SharedPreferences,
        keyStore: KeyStore
    ): ByteArray {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(false)
                .build()
        )
        val secretKey = generator.generateKey()
        val passphrase = ByteArray(PASSPHRASE_BYTES).also(SecureRandom()::nextBytes)
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val ciphertext = cipher.doFinal(passphrase)
            val saved = preferences.edit()
                .putString(KEY_WRAPPED, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .commit()
            check(saved) { "Metadata kunci database gagal disimpan." }
            return passphrase
        } catch (error: Exception) {
            runCatching { keyStore.deleteEntry(keyAlias) }
            passphrase.fill(0)
            throw error
        }
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val DEFAULT_KEY_ALIAS = "chef_os_database_key_v1"
        const val DEFAULT_PREFERENCES = "chef_os_database_key_v1"
        const val KEY_WRAPPED = "wrapped_passphrase"
        const val KEY_IV = "wrap_iv"
        const val PASSPHRASE_BYTES = 32
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        const val GCM_TAG_BYTES = GCM_TAG_BITS / 8
    }
}
