package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.network.services.TasksService
import javax.inject.Inject

class TasksRepository @Inject constructor(private val tasksService: TasksService) {
    suspend fun create(sessionId: Long, request: TaskCreateRequest) {
        tasksService.createTask(sessionId, request)
    }
}
