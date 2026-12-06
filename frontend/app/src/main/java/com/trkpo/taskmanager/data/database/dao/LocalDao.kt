package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.trkpo.taskmanager.data.database.model.*
import com.trkpo.taskmanager.data.network.responses.NotificationResponse

@Dao
interface LocalDao {
    @Insert suspend fun insert(admin: LocalAdmin)
    @Insert suspend fun insert(member: LocalMember): Long
    @Insert suspend fun insert(invite: LocalInvite)
    @Insert suspend fun insert(notification: LocalNotification)
    @Update suspend fun update(member: LocalMember)

    @Query("SELECT * FROM local_admins WHERE server = :server")
    suspend fun admin(server: String): LocalAdmin?

    @Query("SELECT * FROM teams WHERE serverId = :serverId AND name = :name")
    suspend fun team(serverId: Long, name: String): Team?

    @Query("SELECT * FROM teams WHERE id = :id")
    suspend fun team(id: Long): Team

    @Query("SELECT * FROM local_members WHERE teamId = :teamId ORDER BY name")
    suspend fun members(teamId: Long): List<LocalMember>

    @Query("SELECT * FROM local_members WHERE teamId = :teamId AND name = :name")
    suspend fun member(teamId: Long, name: String): LocalMember?

    @Query("""SELECT m.* FROM local_members m JOIN sessions s ON m.teamId = s.teamId AND m.name = s.role
              WHERE s.id = :sessionId""")
    suspend fun sessionMember(sessionId: Long): LocalMember?

    @Query("""SELECT m.* FROM local_invites i JOIN local_members m ON m.id = i.memberId
              JOIN teams t ON t.id = m.teamId JOIN servers s ON s.id = t.serverId
              WHERE s.link = :server AND i.tokenHash = :hash""")
    suspend fun invitedMember(server: String, hash: String): LocalMember?

    @Query("DELETE FROM local_invites WHERE memberId = :id")
    suspend fun deleteInvites(id: Long)

    @Query("DELETE FROM local_members WHERE id = :id")
    suspend fun deleteMember(id: Long)

    @Query("SELECT * FROM tasks WHERE localTeamId = :teamId ORDER BY updatedAt, id")
    suspend fun tasks(teamId: Long): List<Task>

    @Query("SELECT * FROM tasks WHERE localTeamId = :teamId AND id = :id")
    suspend fun task(teamId: Long, id: String): Task?

    @Query("""SELECT n.id, n.type, n.taskId, n.taskTitle, t.name AS teamId,
              actor.name AS actorId, n.isRead FROM local_notifications n
              JOIN local_members owner ON owner.id = n.recipientId JOIN teams t ON t.id = owner.teamId
              LEFT JOIN local_members actor ON actor.id = n.actorId
              WHERE n.recipientId = :recipient ORDER BY n.createdAt DESC, n.rowid DESC""")
    suspend fun notifications(recipient: Long): List<NotificationResponse>

    @Query("UPDATE local_notifications SET isRead = 1 WHERE id = :id AND recipientId = :recipient")
    suspend fun markRead(id: String, recipient: Long): Int

    @Query("UPDATE local_notifications SET taskId = NULL WHERE taskId = :taskId")
    suspend fun detachTask(taskId: String)

    @Query("DELETE FROM local_notifications WHERE recipientId = :id")
    suspend fun deleteNotifications(id: Long)
}
