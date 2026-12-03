package com.trkpo.taskmanager.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject

class EncryptionRepositoryImpl @Inject constructor(
    private val keyStore: KeyStore
) : EncryptionRepository {
    init {
        generateSymmetricKey()
    }

    override fun encrypt(text: String): EncryptionResult {
        val key = keyStore.getKey(KEY_ALIAS, null)
        val cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val cipherText = cipher.doFinal(text.toByteArray())
        val iv = cipher.iv
        return EncryptionResult(cipherText, iv)
    }

    override fun decrypt(cipherText: ByteArray, iv: ByteArray): String {
        val key = keyStore.getKey(KEY_ALIAS, null)
        val cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM)
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        return cipher.doFinal(cipherText).decodeToString()
    }

    private fun generateSymmetricKey() {
        if (keyStore.containsAlias(KEY_ALIAS)) return
        val keygen = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val parameterSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keygen.init(parameterSpec)
        keygen.generateKey()
    }

    companion object {
        private const val KEY_ALIAS = "OneKeyToRuleThemAll"
        private const val ENCRYPTION_ALGORITHM = "AES/GCM/NoPadding"
    }
}
