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
    suspend fun create(team: Team)

    @Delete
    suspend fun delete(team: Team)

    @Query("SELECT * FROM teams WHERE name = :name")
    suspend fun getFull(name: String): Flow<Team?>
}
