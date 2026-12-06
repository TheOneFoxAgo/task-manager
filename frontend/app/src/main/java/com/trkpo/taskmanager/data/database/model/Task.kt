package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "tasks"
)
data class Task(
    @PrimaryKey val id: String,
    val teamId: String,
    val title: String,
    val description: String?,
    val isOpen: Boolean,
    val creatorId: Member,
    val assigneesIds: List<Member>,
    val executorId: Member?,
    val updatedAt: LocalDate,
    val localTeamId: Long? = null,
)
