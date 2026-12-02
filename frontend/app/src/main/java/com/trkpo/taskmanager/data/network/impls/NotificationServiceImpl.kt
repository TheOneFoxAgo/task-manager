package com.trkpo.taskmanager.data.network.impls

import com.trkpo.taskmanager.data.network.Client
import com.trkpo.taskmanager.data.network.responses.NotificationResponse
import com.trkpo.taskmanager.data.network.services.NotificationService
import javax.inject.Inject

class NotificationServiceImpl @Inject constructor(
    val client: Client
) : NotificationService {
    override suspend fun list(sessionId: Long): List<NotificationResponse> =
        client.sessionRequest(
            sessionId,
            url = "notifications",
            method = "GET",
        )

    override suspend fun markAsRead(sessionId: Long, notificationId: String): Unit =
        client.sessionRequest(
            sessionId,
            url = "notifications/${notificationId}/read",
            method = "POST"
        )
}
