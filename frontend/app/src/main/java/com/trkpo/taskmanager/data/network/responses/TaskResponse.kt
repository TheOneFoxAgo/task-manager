package com.trkpo.taskmanager.data.network.responses

import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import kotlinx.datetime.LocalDate

import kotlinx.serialization.Serializable

@Serializable
data class TaskResponse(
    val id: String,
    val teamId: String,
    val title: String,
    val description: String?,
    val isOpen: Boolean,
    val creatorId: String,
    val assigneesIds: Set<String>,
    val executorId: String?,
    val updatedAt: LocalDate,
) {
    fun toEntity(): Task = Task(
        id = id,
        teamId = teamId,
        title = title,
        description = description,
        isOpen = isOpen,
        creatorId = Member(creatorId),
        assigneesIds = assigneesIds.map { Member(it) },
        executorId = executorId?.let { Member(it) },
        updatedAt = updatedAt
    )
}
