package com.trkpo.taskmanager.data.network.responses

import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

import kotlinx.serialization.Serializable

@Serializable
data class TaskResponse(
    val id: String,
    val teamId: String,
    val title: String,
    val description: String?,
    val isOpen: Boolean,
    val creatorId: String,
    val assigneeIds: List<String>,
    val executorId: String?,
    val updatedAt: String,
) {
    fun toEntity(): Task = Task(
        id = id,
        teamId = teamId,
        title = title,
        description = description,
        isOpen = isOpen,
        creatorId = Member(creatorId),
        assigneesIds = assigneeIds.map { Member(it) },
        executorId = executorId?.let { Member(it) },
        updatedAt = Instant.parse(updatedAt).toLocalDateTime(TimeZone.UTC).date
    )
}
