package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.database.model.Team
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun create(task: Task)

    @Update
    suspend fun update(vararg tasks: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM tasks WHERE isOpen = 1")
    fun open(): Flow<List<Task>>

    @Query(
        """
        SELECT * FROM tasks WHERE isOpen = 0 AND executorId IN (
            SELECT role FROM sessions JOIN teams
            ON sessions.teamId = teams.id WHERE teams.name = tasks.teamId
        )
        """
    )
    fun done(): Flow<List<Task>>

    @Query(
        """
        SELECT * FROM tasks WHERE isOpen = 1 AND executorId IN (
            SELECT role FROM sessions JOIN teams
            ON sessions.teamId = teams.id WHERE teams.name = tasks.teamId
        )
        """
    )
    fun inProgress(): Flow<List<Task>>

    @Query(
        """
            SELECT teams.* FROM tasks 
            JOIN teams ON tasks.teamId = teams.name
            WHERE tasks.id = :id
        """
    )
    suspend fun team(id: String): Team

    @Query("UPDATE tasks SET executorId = :member WHERE id = :id")
    suspend fun markAsInProgress(id: Long, member: Member)

    @Query("UPDATE tasks SET isOpen = 0 WHERE id = :id")
    suspend fun markAsDone(id: Long)
}
