package com.trkpo.taskmanager.data.local

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import com.trkpo.taskmanager.data.database.Database
import com.trkpo.taskmanager.data.network.services.NotificationService
import javax.inject.Inject

class RoomNotificationService @Inject constructor(private val db: Database) : NotificationService {
    override suspend fun list(sessionId: Long) = db.withReadTransaction {
        val dao = db.localDao()
        val owner = requireNotNull(dao.sessionMember(sessionId)) { "Invalid session" }
        dao.notifications(owner.id)
    }

    override suspend fun markAsRead(sessionId: Long, notificationId: String) {
        db.withWriteTransaction {
            val dao = db.localDao()
            val owner = requireNotNull(dao.sessionMember(sessionId)) { "Invalid session" }
            require(dao.markRead(notificationId, owner.id) == 1) { "Notification not found" }
        }
    }
}
