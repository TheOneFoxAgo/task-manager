package com.trkpo.taskmanager.data.network.requests

import kotlinx.serialization.Serializable

@Serializable
data class LoginByLinkRequest (
    val password: String,
)
