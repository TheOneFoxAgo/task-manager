package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.trkpo.taskmanager.data.database.model.Session

@Dao
interface SessionDao {
    @Insert
    suspend fun create(session: Session): Long

    @Query("SELECT id FROM sessions WHERE teamId = :teamId AND role = :role")
    suspend fun findId(teamId: Long, role: String): Long?

    @Query("DELETE FROM sessions WHERE teamId = :teamId AND role = :role")
    suspend fun revoke(teamId: Long, role: String)

    @Query("UPDATE sessions SET role = :newName WHERE teamId = :teamId AND role = :oldName")
    suspend fun rename(teamId: Long, oldName: String, newName: String)

    @Update
    suspend fun update(session: Session)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT teamId FROM sessions WHERE id = :id")
    suspend fun teamId(id: Long): Long

    @Query("SELECT role FROM sessions WHERE id = :id")
    suspend fun role(id: Long): String

    @Query("SELECT id FROM sessions WHERE teamId = :teamId")
    suspend fun findForTeam(teamId: Long): Long

    @Query(
        """
        SELECT servers.link AS server, sessions.role AS role,
        sessions.password AS password, sessions.iv AS iv
        FROM sessions JOIN teams ON sessions.teamId = teams.id
        JOIN servers ON teams.serverId = servers.id
        WHERE sessions.id = :id
        """
    )
    suspend fun credentials(id: Long): SessionCredentials
}

class SessionCredentials(
    val server: String,
    val role: String,
    val password: ByteArray,
    val iv: ByteArray,
)
