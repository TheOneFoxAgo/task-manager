package com.trkpo.taskmanager.data.network.responses

import kotlinx.serialization.Serializable

@Serializable
data class InviteTokenResponse(
    val token: String,
)
