package com.trkpo.taskmanager.data.security

import java.security.MessageDigest

interface EncryptionManager {
    fun encrypt(text: String): EncryptionResult
    fun decrypt(cipherText: ByteArray, iv: ByteArray): String
}
