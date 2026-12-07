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
        SELECT servers.link AS server, COALESCE(sessions.adminLogin, sessions.role) AS login,
        COALESCE(admin.password, sessions.password) AS password,
        COALESCE(admin.iv, sessions.iv) AS iv
        FROM sessions JOIN teams ON sessions.teamId = teams.id
        JOIN servers ON teams.serverId = servers.id
        LEFT JOIN admin ON admin.serverId = servers.id AND admin.login = sessions.adminLogin
        WHERE sessions.id = :id AND (sessions.adminLogin IS NULL OR admin.login IS NOT NULL)
        """
    )
    suspend fun credentials(id: Long): SessionCredentials?
}

class SessionCredentials(
    val server: String,
    val login: String,
    val password: ByteArray,
    val iv: ByteArray,
)
