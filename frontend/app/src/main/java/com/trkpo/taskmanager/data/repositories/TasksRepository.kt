package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.TaskDao
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.network.services.TasksService
import com.trkpo.taskmanager.data.network.requests.TaskListRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TasksRepository @Inject constructor(
    val tasksService: TasksService,
    val taskDao: TaskDao,
) {
    suspend fun create(sessionId: Long, request: TaskCreateRequest) {
        val response = tasksService.createTask(sessionId, request)
        taskDao.create(response.toEntity())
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
        val sessionId = executorSession(taskId)
        val response = tasksService.decline(sessionId, taskId)
        taskDao.update(response.toEntity())
    }

    suspend fun markAsDone(taskId: String) {
        val sessionId = executorSession(taskId)
        val response = tasksService.complete(sessionId, taskId)
        taskDao.update(response.toEntity())
    }

    private suspend fun executorSession(taskId: String): Long =
        checkNotNull(taskDao.executorSessionId(taskId)) { "Не найдена сессия исполнителя задачи" }

    suspend fun refresh(sessionId: Long, teamName: String) {
        val tasks = tasksService.tasksList(sessionId, teamName, TaskListRequest(null))
        taskDao.upsert(tasks.map { it.toEntity() })
    }

    fun relevant(teamName: String, member: Member): Flow<List<Task>> = taskDao.open(teamName).map {
        it.filter { task ->
            task.creatorId == member || task.executorId == member || member in task.assigneesIds
        }
    }

    fun inProgress(): Flow<List<Task>> = taskDao.inProgress()
    fun done(): Flow<List<Task>> = taskDao.done()
}
