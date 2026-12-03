package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Delete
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

    @Delete(entity = Session::class)
    suspend fun delete(teamAndRole: TeamAndRole)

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

data class TeamAndRole(
    val teamId: Long,
    val role: String
)

class SessionCredentials(
    val server: String,
    val role: String,
    val password: ByteArray,
    val iv: ByteArray,
)
