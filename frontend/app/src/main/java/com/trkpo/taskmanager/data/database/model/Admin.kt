package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.ForeignKey

@Entity(
    tableName = "admin",
    primaryKeys = ["serverId", "login"],
    foreignKeys = [
        ForeignKey(
            entity = Server::class,
            parentColumns = ["id"],
            childColumns = ["serverId"],
            onDelete = ForeignKey.CASCADE,
        )
    ]
)
data class Admin(
    val serverId: Long,
    val login: String,
    val password: String
)
