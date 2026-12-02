package com.trkpo.taskmanager.data.network.requests

import kotlinx.serialization.Serializable

@Serializable
data class TaskCreateRequest(
    val teamId: String,
    val title: String,
    val description: String?,
    val assigneeIds: List<String>
)
