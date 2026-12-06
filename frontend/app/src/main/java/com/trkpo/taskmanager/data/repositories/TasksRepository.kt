package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.TaskDao
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.network.services.TasksService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TasksRepository @Inject constructor(
    val tasksService: TasksService,
    val taskDao: TaskDao,
    val sessionRepository: SessionRepository,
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

    suspend fun delete(sessionId: Long, taskId: String) {
        tasksService.delete(sessionId, taskId)
        taskDao.delete(taskId)
    }

    suspend fun take(sessionId: Long, taskId: String) {
        val response = tasksService.take(sessionId, taskId)
        taskDao.update(response.toEntity())
    }

    suspend fun reject(taskId: String) {
        val team = taskDao.team(taskId)
        val sessionId = sessionRepository.findForTeam(team.id)
        val response = tasksService.decline(sessionId, taskId)
        taskDao.update(response.toEntity())
    }

    suspend fun markAsDone(taskId: String) {
        val team = taskDao.team(taskId)
        val sessionId = sessionRepository.findForTeam(team.id)
        val response = tasksService.complete(sessionId, taskId)
        taskDao.update(response.toEntity())
    }

    fun relevant(member: Member): Flow<List<Task>> = taskDao.open().map {
        it.filter { task ->
            task.creatorId == member || (task.executorId == null && task.assigneesIds.contains(
                member
            ))
        }
    }

    fun inProgress(): Flow<List<Task>> = taskDao.inProgress()
    fun done(): Flow<List<Task>> = taskDao.done()
}
