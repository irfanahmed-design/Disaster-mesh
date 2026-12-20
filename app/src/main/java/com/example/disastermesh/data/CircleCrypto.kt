package com.example.disastermesh.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Symmetric AES-GCM helper for Private Family Circle messages derived from an in-person phrase.
 */
object CircleCrypto {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    fun encrypt(plainText: String, phrase: String): String {
        val key = deriveKey(phrase)
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = iv + ciphertext
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decryptOrNull(encodedPayload: String, phrase: String): String? {
        if (phrase.isBlank()) return null
        return runCatching {
            val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
            if (combined.size <= IV_BYTES) return null
            val iv = combined.copyOfRange(0, IV_BYTES)
            val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(phrase), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun deriveKey(phrase: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("disaster-mesh-circle:" + phrase.trim()).toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }
}
