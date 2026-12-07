package com.trkpo.taskmanager.data.network.responses

import kotlinx.serialization.Serializable

@Serializable
data class NotificationResponse(
    val id: String,
    val type: String,
    val taskId: String?,
    val taskTitle: String,
    val teamId: String,
    val actorId: String?,
    val isRead: Boolean,
)
