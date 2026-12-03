package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import com.trkpo.taskmanager.data.database.model.Team
import kotlinx.coroutines.flow.Flow

@Dao
interface TeamDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun create(team: Team)

    @Update
    suspend fun update(team: Team)

    @Delete
    suspend fun delete(team: Team)

    @Query("SELECT id FROM teams WHERE name = :name")
    suspend fun id(name: String): Long

    @Query("SELECT * FROM teams WHERE name = :name")
    fun getFull(name: String): Flow<Team?>

    @Query("SELECT EXISTS (SELECT 1 FROM teams WHERE serverId = :serverId)")
    suspend fun teamExistsForServer(serverId: Long): Boolean
}
