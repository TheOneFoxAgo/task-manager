package com.trkpo.taskmanager.data.network.impls

import com.trkpo.taskmanager.data.network.Client
import com.trkpo.taskmanager.data.network.responses.NotificationResponse
import com.trkpo.taskmanager.data.network.services.NotificationService
import javax.inject.Inject

class NotificationServiceImpl @Inject constructor(
    val client: Client
) : NotificationService {
    override suspend fun list(sessionId: Long, team: String, offset: Int): List<NotificationResponse> =
        client.sessionRequest(
            sessionId,
            url = "notifications",
            method = "GET",
            query = mapOf("teamId" to team, "limit" to NotificationService.PAGE_SIZE.toString(), "offset" to offset.toString()),
        )

    override suspend fun markAsRead(sessionId: Long, team: String, notificationId: String): Unit =
        client.sessionRequest(
            sessionId,
            url = "notifications/${notificationId}/read",
            method = "POST",
            query = mapOf("teamId" to team)
        )
}
