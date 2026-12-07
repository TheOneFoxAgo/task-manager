package com.trkpo.taskmanager.data.network.responses

import kotlinx.serialization.Serializable

@Serializable
data class TeamResponse(
    val name: String,
    val description: String? = null,
    val isAdmin: Boolean,
    val membersCount: Int,
)
