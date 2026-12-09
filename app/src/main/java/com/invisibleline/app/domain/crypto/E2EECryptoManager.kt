package com.invisibleline.app.domain.crypto

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * رمزنگاری سرتاسری AES-256-GCM برای تمام پیام‌ها، عکس‌های WebP و سیگنال‌های P2P.
 * هیچ سرور واسطه‌ای کلید رمزگشایی را در اختیار ندارد.
 */
class E2EECryptoManager {

    private val secureRandom = SecureRandom()

    fun generateSharedSecretBase64(): String {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256, secureRandom)
        val secretKey: SecretKey = keyGen.generateKey()
        return Base64.encodeToString(secretKey.encoded, Base64.NO_WRAP)
    }

    fun encrypt(plainBytes: ByteArray, sharedSecretBase64: String): ByteArray {
        val keyBytes = Base64.decode(sharedSecretBase64, Base64.NO_WRAP)
        val secretKey = SecretKeySpec(keyBytes, "AES")

        val iv = ByteArray(GCM_IV_LENGTH)
        secureRandom.nextBytes(iv)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val cipherText = cipher.doFinal(plainBytes)

        return iv + cipherText
    }

    fun decrypt(encryptedBytes: ByteArray, sharedSecretBase64: String): ByteArray {
        require(encryptedBytes.size > GCM_IV_LENGTH) { "Invalid encrypted payload" }
        val keyBytes = Base64.decode(sharedSecretBase64, Base64.NO_WRAP)
        val secretKey = SecretKeySpec(keyBytes, "AES")

        val iv = encryptedBytes.copyOfRange(0, GCM_IV_LENGTH)
        val cipherText = encryptedBytes.copyOfRange(GCM_IV_LENGTH, encryptedBytes.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(cipherText)
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 128
    }
}
