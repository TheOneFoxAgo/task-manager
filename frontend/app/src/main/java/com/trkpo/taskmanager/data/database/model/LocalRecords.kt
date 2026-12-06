package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(tableName = "local_admins")
data class LocalAdmin(@PrimaryKey val server: String, val login: String, val password: ByteArray, val iv: ByteArray)

@Entity(tableName = "local_members", indices = [Index("teamId", "name", unique = true)])
data class LocalMember(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teamId: Long,
    val name: String,
    val password: ByteArray? = null,
    val iv: ByteArray? = null,
)

@Entity(tableName = "local_invites", indices = [Index("memberId")])
data class LocalInvite(@PrimaryKey val tokenHash: String, val memberId: Long)

@Entity(tableName = "local_notifications", indices = [Index("recipientId")])
data class LocalNotification(
    @PrimaryKey val id: String,
    val recipientId: Long,
    val type: String,
    val taskId: String?,
    val taskTitle: String,
    val actorId: Long,
    val createdAt: Long,
    val isRead: Boolean = false,
)
