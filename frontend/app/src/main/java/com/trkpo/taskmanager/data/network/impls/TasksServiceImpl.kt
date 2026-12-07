package com.trkpo.taskmanager.data.network.impls

import com.trkpo.taskmanager.data.network.Client
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.network.requests.TaskListRequest
import com.trkpo.taskmanager.data.network.responses.TaskResponse
import com.trkpo.taskmanager.data.network.services.TasksService
import javax.inject.Inject

class TasksServiceImpl @Inject constructor(
    val client: Client
) : TasksService {
    override suspend fun createTask(sessionId: Long, request: TaskCreateRequest): TaskResponse =
        client.sessionRequest(
            sessionId,
            url = "tasks",
            method = "POST",
            body = request
        )

    override suspend fun tasksList(
        sessionId: Long,
        teamName: String,
        request: TaskListRequest
    ): List<TaskResponse> =
        client.sessionRequest(
            sessionId,
            url = "tasks/list",
            method = "POST",
            body = request,
            query = mapOf("teamId" to teamName)
        )

    override suspend fun completedTasks(sessionId: Long): List<TaskResponse> =
        client.sessionRequest(
            sessionId,
            url = "tasks/completed",
            method = "GET",
        )

    override suspend fun get(
        sessionId: Long,
        taskId: String
    ): TaskResponse = client.sessionRequest(
        sessionId,
        url = "tasks/${taskId}",
        method = "GET"
    )

    override suspend fun delete(
        sessionId: Long,
        taskId: String
    ): Unit = client.sessionRequest(
        sessionId,
        url = "tasks/${taskId}",
        method = "DELETE"
    )

    override suspend fun take(
        sessionId: Long,
        taskId: String
    ): TaskResponse = client.sessionRequest(
        sessionId,
        url = "tasks/${taskId}/take",
        method = "POST",
    )

    override suspend fun decline(
        sessionId: Long,
        taskId: String
    ): TaskResponse = client.sessionRequest(
        sessionId,
        url = "tasks/${taskId}/decline",
        method = "POST",
    )

    override suspend fun complete(
        sessionId: Long,
        taskId: String
    ): TaskResponse = client.sessionRequest(
        sessionId,
        url = "tasks/${taskId}/complete",
        method = "POST",
    )
}
