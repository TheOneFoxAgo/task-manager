package com.trkpo.taskmanager.data.network.requests

import kotlinx.serialization.Serializable

@Serializable
data class AdminLoginRequest(
    val login: String,
    val password: String,
)
