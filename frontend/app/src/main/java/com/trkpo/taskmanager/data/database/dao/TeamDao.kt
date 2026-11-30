package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import androidx.room3.Upsert
import com.trkpo.taskmanager.data.database.model.Team
import kotlinx.coroutines.flow.Flow

@Dao
interface TeamDao {
    @Upsert
    fun create(team: Team)

    @Delete
    fun delete(team: Team)

    @Query("SELECT name, serverId, NULL as members FROM teams")
    fun list(): Flow<List<Team>>

    @Query("SELECT * FROM teams WHERE name = :name")
    fun getFull(name: String): Flow<Team?>
}
