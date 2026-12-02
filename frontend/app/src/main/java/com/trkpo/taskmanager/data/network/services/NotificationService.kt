package com.trkpo.taskmanager.data.network.services

import com.trkpo.taskmanager.data.network.responses.NotificationResponse

interface NotificationService {
    suspend fun list(sessionId: Long): List<NotificationResponse>
    suspend fun markAsRead(sessionId: Long, notificationId: String)
}
