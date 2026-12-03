package com.trkpo.taskmanager.data.security

interface EncryptionRepository {
    fun encrypt(text: String): EncryptionResult
    fun decrypt(cipherText: ByteArray, iv: ByteArray): String
}
