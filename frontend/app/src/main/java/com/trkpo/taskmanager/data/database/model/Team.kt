package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

@Entity(
    tableName = "teams",
    foreignKeys = [
        ForeignKey(
            entity = Server::class,
            parentColumns = ["id"],
            childColumns = ["serverId"],
            onDelete = ForeignKey.RESTRICT,
        )
    ]
)
data class Team(
    @PrimaryKey(autoGenerate = true) val id: Int,
    val name: String,
    val serverId: Int,
    val members: List<Member>?,
)
