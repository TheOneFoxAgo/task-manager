package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "teams",
    indices = [
        Index("serverId"),
        Index("name", "serverId", unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = Server::class,
            parentColumns = ["id"],
            childColumns = ["serverId"],
            onDelete = ForeignKey.CASCADE,
        )
    ]
)
data class Team(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val description: String?,
    val serverId: Long,
    val members: List<Member>?,
)
