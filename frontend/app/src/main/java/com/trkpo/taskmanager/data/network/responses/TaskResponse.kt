package com.trkpo.taskmanager.data.network.responses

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
)
