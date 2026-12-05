package com.trkpo.taskmanager.data.security

interface EncryptionManager {
    fun encrypt(text: String): EncryptionResult
    fun decrypt(cipherText: ByteArray, iv: ByteArray): String
}
