package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

@Entity(
    tableName = "sessions",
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
    @PrimaryKey(autoGenerate = true) val id: Long,
    val teamId: Long,
    val role: String,
    val password: String,
)
