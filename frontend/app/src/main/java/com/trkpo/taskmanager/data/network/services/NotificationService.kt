package com.trkpo.taskmanager.data.network.services

import com.trkpo.taskmanager.data.network.responses.NotificationResponse

interface NotificationService {
    suspend fun list(sessionId: Long, team: String, offset: Int): List<NotificationResponse>
    suspend fun markAsRead(sessionId: Long, team: String, notificationId: String)

    companion object {
        const val PAGE_SIZE = 100
    }
}
