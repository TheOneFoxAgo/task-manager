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
    private val tasksService: TasksService,
    private val taskDao: TaskDao,
) {
    suspend fun create(sessionId: Long, request: TaskCreateRequest) {
        tasksService.createTask(sessionId, request)
    }

    suspend fun delete(sessionId: Long, taskId: String) {
        tasksService.delete(sessionId, taskId)
    }

    suspend fun take(sessionId: Long, taskId: String) {
        tasksService.take(sessionId, taskId)
    }

    suspend fun reject(taskId: String) {
        tasksService.decline(requireNotNull(taskDao.executorSession(taskId)), taskId)
    }

    suspend fun markAsDone(taskId: String) {
        tasksService.complete(requireNotNull(taskDao.executorSession(taskId)), taskId)
    }

    fun relevant(sessionId: Long, member: Member): Flow<List<Task>> = taskDao.open(sessionId).map { tasks ->
        tasks.filter { it.creatorId == member || (it.executorId == null && member in it.assigneesIds) }
    }

    fun inProgress(): Flow<List<Task>> = taskDao.inProgress()
    fun done(): Flow<List<Task>> = taskDao.done()
}
