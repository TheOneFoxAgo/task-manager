package com.trkpo.taskmanager.data.security

import java.security.MessageDigest

fun toSHA256hex(text: String): String {
    val md = MessageDigest.getInstance("SHA-256")
    val hash = md.digest(text.toByteArray())
    return hash.toHexString()
}
