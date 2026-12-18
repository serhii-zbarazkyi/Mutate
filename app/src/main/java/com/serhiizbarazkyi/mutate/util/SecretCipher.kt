package com.serhiizbarazkyi.mutate.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.security.GeneralSecurityException
import java.security.InvalidKeyException
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecretCipher {

    private const val TAG = "SecretCipher"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "mutate_local_secrets_aes_gcm_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "enc:v1:"
    private const val IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    private val keyLock = Any()

    @Volatile
    private var cachedSecretKey: SecretKey? = null

    private fun getOrCreateSecretKey(): SecretKey {
        cachedSecretKey?.let { return it }
        synchronized(keyLock) {
            cachedSecretKey?.let { return it }
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                cachedSecretKey = existing
                return existing
            }

            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                KEYSTORE_PROVIDER
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            return keyGenerator.generateKey().also { cachedSecretKey = it }
        }
    }

    sealed interface DecryptResult {
        data object Empty : DecryptResult
        data class Success(val value: String) : DecryptResult
        data object Failed : DecryptResult
    }

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            PREFIX + Base64.getEncoder().encodeToString(combined)
        } catch (e: GeneralSecurityException) {
            if (e is InvalidKeyException || e is UnrecoverableKeyException) {
                cachedSecretKey = null
            }
            Log.e(TAG, "Encryption failed: ${e.message}")
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Encryption failed: ${e.message}")
            throw GeneralSecurityException("Encryption failed", e)
        }
    }

    fun decryptDetailed(storedValue: String): DecryptResult {
        if (storedValue.isEmpty()) return DecryptResult.Empty
        if (!storedValue.startsWith(PREFIX)) return DecryptResult.Failed
        return try {
            val encoded = storedValue.removePrefix(PREFIX)
            val combined = Base64.getDecoder().decode(encoded)
            if (combined.size <= IV_LENGTH_BYTES) return DecryptResult.Failed
            val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherText = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            )
            DecryptResult.Success(String(cipher.doFinal(cipherText), Charsets.UTF_8))
        } catch (e: Exception) {
            if (e is InvalidKeyException || e is UnrecoverableKeyException) {
                cachedSecretKey = null
            }
            Log.e(TAG, "Decryption failed: ${e.message}")
            DecryptResult.Failed
        }
    }

    fun decryptOrNull(storedValue: String): String? = when (val result = decryptDetailed(storedValue)) {
        DecryptResult.Empty -> ""
        is DecryptResult.Success -> result.value
        DecryptResult.Failed -> null
    }

    fun decrypt(storedValue: String): String = decryptOrNull(storedValue).orEmpty()
}