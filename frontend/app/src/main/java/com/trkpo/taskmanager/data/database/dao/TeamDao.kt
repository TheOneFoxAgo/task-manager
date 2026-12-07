package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.trkpo.taskmanager.data.database.model.Session
import com.trkpo.taskmanager.data.database.model.Team
import kotlinx.coroutines.flow.Flow

@Dao
interface TeamDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun create(team: Team)

    @Update
    suspend fun update(team: Team)

    @Query("DELETE FROM teams WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT id FROM teams WHERE name = :name AND serverId = :serverId")
    suspend fun id(name: String, serverId: Long): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCreatorSession(session: Session)

    @Transaction
    suspend fun saveCreatedTeam(team: Team, role: String, adminLogin: String) {
        create(team)
        val teamId = id(team.name, team.serverId)
        insertCreatorSession(Session(0, teamId, role, byteArrayOf(), byteArrayOf(), adminLogin))
    }

    @Query("SELECT serverId FROM teams WHERE id = :id")
    suspend fun serverId(id: Long): Long

    @Query("SELECT * FROM teams WHERE id = :id")
    fun get(id: Long): Flow<Team>

    @Query("SELECT EXISTS(SELECT 1 FROM sessions WHERE teamId = :teamId)")
    suspend fun hasAssociatedRoles(teamId: Long): Boolean

    @Query(
        """
            SELECT sessions.id AS roleId, sessions.role, teams.id AS teamId,
            teams.name, teams.description,
            EXISTS(SELECT 1 FROM admin WHERE admin.serverId = teams.serverId) AS isAdmin
            FROM teams JOIN sessions ON teams.id = sessions.teamId
            WHERE sessions.adminLogin IS NULL OR EXISTS(
                SELECT 1 FROM admin
                WHERE admin.serverId = teams.serverId AND admin.login = sessions.adminLogin
            )
            """
    )
    fun list(): Flow<List<TeamWithRoleIsAdmin>>

    @Query("SELECT EXISTS (SELECT 1 FROM teams WHERE serverId = :serverId)")
    suspend fun teamExistsForServer(serverId: Long): Boolean
}

data class TeamWithRoleIsAdmin(
    val roleId: Long,
    val role: String,
    val teamId: Long,
    val name: String,
    val description: String?,
    val isAdmin: Boolean,
)
