package com.trkpo.taskmanager.data.network.services

import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.network.requests.TaskListRequest
import com.trkpo.taskmanager.data.network.responses.TaskResponse

interface TasksService {
    suspend fun createTask(sessionId: Long, request: TaskCreateRequest): TaskResponse
    suspend fun tasksList(sessionId: Long, teamName: String, request: TaskListRequest): List<TaskResponse>
    suspend fun completedTasks(sessionId: Long): List<TaskResponse>
    suspend fun get(sessionId: Long, taskId: String): TaskResponse
    suspend fun delete(sessionId: Long, taskId: String)
    suspend fun take(sessionId: Long, taskId: String): TaskResponse
    suspend fun decline(sessionId: Long, taskId: String): TaskResponse
    suspend fun complete(sessionId: Long, taskId: String): TaskResponse
}


