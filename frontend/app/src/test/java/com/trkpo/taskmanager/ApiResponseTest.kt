package com.trkpo.taskmanager

import com.trkpo.taskmanager.data.network.responses.NotificationResponse
import com.trkpo.taskmanager.data.network.responses.TaskResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiResponseTest {
    @Test
    fun decodesTaskCreationResponseFromBackend() {
        val response = Json.decodeFromString<TaskResponse>(
            """{"id":"task","teamId":"Dev","title":"Test","description":null,"isOpen":true,"creatorId":"Owner","assigneeIds":["Alex"],"executorId":null,"updatedAt":"2026-12-07T03:12:34.123Z"}"""
        )
        assertEquals(listOf("Alex"), response.assigneeIds)
        assertEquals("2026-12-07", response.toEntity().updatedAt.toString())
    }

    @Test
    fun decodesAssignedExecutorAfterTakingTask() {
        val response = Json.decodeFromString<TaskResponse>(
            """{"id":"task","teamId":"Dev","title":"Test","description":null,"isOpen":true,"creatorId":"Owner","assigneeIds":["Alex"],"executorId":"Alex","updatedAt":"2026-12-07T04:12:34+01:00"}"""
        )
        assertEquals("Alex", response.toEntity().executorId?.name)
    }

    @Test
    fun decodesNotificationAfterReferencedRecordsAreRemoved() {
        val response = Json.decodeFromString<NotificationResponse>(
            """{"id":"notice","type":"task_deleted","taskId":null,"taskTitle":"Test","teamId":"Dev","actorId":null,"isRead":false}"""
        )
        assertNull(response.taskId)
        assertNull(response.actorId)
    }
}
