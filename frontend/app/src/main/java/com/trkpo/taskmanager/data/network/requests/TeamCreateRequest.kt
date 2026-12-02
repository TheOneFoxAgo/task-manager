package com.trkpo.taskmanager.data.network.requests

import kotlinx.serialization.Serializable

@Serializable
data class TeamCreateRequest(
    val name: String,
    val description: String?,
    val members: Set<String>,
    val creatorName: String,
)
