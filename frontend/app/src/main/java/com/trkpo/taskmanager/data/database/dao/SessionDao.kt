package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Query
import androidx.room3.Upsert
import com.trkpo.taskmanager.data.database.model.Session
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Upsert
    fun create(session: Session)

    @Delete(entity = Session::class)
    fun delete(teamAndRole: TeamAndRole)

    @Query("SELECT * FROM sessions WHERE teamId = :teamId AND role = :role")
    fun credentials(teamId: Int, role: String): Flow<Session>
}

data class TeamAndRole(
    val teamId: Int,
    val role: String
)
