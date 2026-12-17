package com.chefos.app.domain.auth

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Salted PBKDF2 so that a PIN is never stored as text. */
object PinHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun requireValid(pin: String) =
        require(pin.length in 6..8 && pin.all { it in '0'..'9' }) { "PIN harus 6–8 digit angka." }

    fun newSalt(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()

    fun hash(pin: String, salt: String): String {
        val characters = pin.toCharArray()
        val spec = PBEKeySpec(characters, salt.toByteArray(), ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.toHex()
        } finally {
            spec.clearPassword()
            characters.fill('\\u0000')
        }
    }

    fun matches(pin: String, salt: String, expected: String): Boolean =
        MessageDigest.isEqual(hash(pin, salt).toByteArray(), expected.toByteArray())

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
