package com.trkpo.taskmanager.data.network.responses

import kotlinx.serialization.Serializable

@Serializable
data class LoginByLinkResponse(
    val teamName: String,
    val memberName: String,
)
