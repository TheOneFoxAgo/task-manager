package com.trkpo.taskmanager.data.local

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import com.trkpo.taskmanager.data.database.Database
import com.trkpo.taskmanager.data.database.model.*
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.network.requests.TaskListRequest
import com.trkpo.taskmanager.data.network.responses.TaskResponse
import com.trkpo.taskmanager.data.network.services.TasksService
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal fun today() = Clock.System.now().toLocalDateTime(TimeZone.UTC).date

private fun Task.response() = TaskResponse(
    id, teamId, title, description, isOpen, creatorId.name,
    assigneesIds.map { it.name }.toSet(), executorId?.name, updatedAt
)

class RoomTasksService @Inject constructor(private val db: Database) : TasksService {
    private val dao get() = db.localDao()

    private suspend fun actor(sessionId: Long) = requireNotNull(dao.sessionMember(sessionId)) { "Invalid session" }
    private suspend fun task(actor: LocalMember, id: String) =
        requireNotNull(dao.task(actor.teamId, id)) { "Task not found" }

    private suspend fun notify(recipient: Long, actor: Long, task: Task, type: String, taskId: String? = task.id) {
        dao.insert(LocalNotification(UUID.randomUUID().toString(), recipient, type, taskId,
            task.title, actor, System.currentTimeMillis()))
    }

    override suspend fun createTask(sessionId: Long, request: TaskCreateRequest) = db.withWriteTransaction {
        val actor = actor(sessionId)
        val team = dao.team(actor.teamId)
        require(request.teamId == team.name && request.title.length in 1..100)
        require((request.description?.length ?: 0) <= 2000)
        val names = request.assigneeIds
        require(names.isNotEmpty() && names.distinct().size == names.size)
        val members = dao.members(team.id).associateBy { it.name }
        val recipients = names.map { requireNotNull(members[it]) { "Unknown recipient" } }
        val task = Task(UUID.randomUUID().toString(), team.name, request.title, request.description,
            true, Member(actor.name), names.map(::Member), null, today())
        db.taskDao().create(task)
        dao.insert(LocalTaskTeam(task.id, team.id))
        for (recipient in recipients) notify(recipient.id, actor.id, task, "task_created")
        task.response()
    }

    override suspend fun tasksList(sessionId: Long, request: TaskListRequest) = db.withReadTransaction {
        dao.tasks(actor(sessionId).teamId)
            .filter { request.updatedAfter == null || it.updatedAt > request.updatedAfter }
            .map { it.response() }
    }

    override suspend fun completedTasks(sessionId: Long) = db.withReadTransaction {
        val actor = actor(sessionId)
        dao.tasks(actor.teamId).asReversed().filter { !it.isOpen && it.executorId?.name == actor.name }
            .map { it.response() }
    }

    override suspend fun get(sessionId: Long, taskId: String) = db.withReadTransaction {
        task(actor(sessionId), taskId).response()
    }

    private suspend fun change(sessionId: Long, taskId: String, event: String,
                               transition: (Task, Member) -> Task): TaskResponse = db.withWriteTransaction {
        val actor = actor(sessionId)
        val old = task(actor, taskId)
        check(old.isOpen) { "Task is closed" }
        val updated = transition(old, Member(actor.name)).copy(updatedAt = today())
        db.taskDao().update(updated)
        val creator = requireNotNull(dao.member(actor.teamId, old.creatorId.name))
        notify(creator.id, actor.id, updated, event)
        updated.response()
    }

    override suspend fun take(sessionId: Long, taskId: String) = change(sessionId, taskId, "task_taken") { task, me ->
        require(me in task.assigneesIds)
        check(task.executorId == null)
        task.copy(executorId = me)
    }

    override suspend fun decline(sessionId: Long, taskId: String) = change(sessionId, taskId, "task_declined") { task, me ->
        require(task.executorId == me)
        task.copy(executorId = null)
    }

    override suspend fun complete(sessionId: Long, taskId: String) = change(sessionId, taskId, "task_completed") { task, me ->
        require(task.executorId == me)
        task.copy(isOpen = false)
    }

    override suspend fun delete(sessionId: Long, taskId: String) {
        db.withWriteTransaction {
            val actor = actor(sessionId)
            val task = task(actor, taskId)
            require(task.creatorId.name == actor.name)
            task.executorId?.let { executor ->
                val recipient = requireNotNull(dao.member(actor.teamId, executor.name))
                notify(recipient.id, actor.id, task, "task_deleted", null)
            }
            dao.detachTask(task.id)
            db.taskDao().delete(task)
        }
    }
}
