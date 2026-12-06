package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.TaskDao
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.network.services.TasksService
import javax.inject.Inject

class TasksRepository @Inject constructor(
    val tasksService: TasksService,
    val taskDao: TaskDao,
) {
    suspend fun create(sessionId: Long, request: TaskCreateRequest) {
        val response = tasksService.createTask(sessionId, request)
        taskDao.create(
            Task(
                id = response.id,
                teamId = response.teamId,
                title = response.title,
                description = response.description,
                isOpen = response.isOpen,
                creatorId = Member(response.creatorId),
                assigneesIds = response.assigneesIds.map { Member(it) },
                executorId = response.executorId?.let { Member(it) },
                updatedAt = response.updatedAt
            )
        )
    }
}
