package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic 4-digit PIN hashing using salted PBKDF2-HMAC-SHA256
 * with constant-time comparison. Never stores plaintext PINs.
 */
object PinSecurityUtils {
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        return try {
            val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            val skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            Base64.encodeToString(skf.generateSecret(spec).encoded, Base64.NO_WRAP)
        } catch (_: Exception) {
            val digest = MessageDigest.getInstance("SHA-256")
            var current = salt + pin.toByteArray(Charsets.UTF_8)
            repeat(1200) {
                digest.reset()
                current = digest.digest(current)
            }
            Base64.encodeToString(current, Base64.NO_WRAP)
        }
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        val actual = Base64.decode(hashPin(pin, saltBase64), Base64.NO_WRAP)
        val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
        return MessageDigest.isEqual(actual, expected)
    }
}
