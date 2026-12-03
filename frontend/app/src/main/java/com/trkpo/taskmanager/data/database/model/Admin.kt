package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "admin",
    indices = [Index("serverId", unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = Server::class,
            parentColumns = ["id"],
            childColumns = ["serverId"],
            onDelete = ForeignKey.CASCADE,
        )
    ]
)
class Admin(
    @PrimaryKey val serverId: Long,
    val login: String,
    val password: ByteArray,
    val iv: ByteArray,
)
