package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import com.trkpo.taskmanager.data.database.dao.TeamId

@Entity(
    tableName = "sessions",
    primaryKeys = ["team", "role"],
    foreignKeys = [
        ForeignKey(
            entity = Team::class,
            parentColumns = ["id"],
            childColumns = ["teamId"],
            onDelete = ForeignKey.CASCADE,
        )
    ]
)
data class Session(
    val teamId: TeamId,
    val role: String,
    val password: String,
)
