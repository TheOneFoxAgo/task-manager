package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import androidx.room3.Upsert
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun create(task: Task)

    @Update
    suspend fun update(vararg tasks: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    @Upsert
    suspend fun upsert(tasks: List<Task>)

    @Query("SELECT * FROM tasks WHERE isOpen = 1 AND teamId = :teamName")
    fun open(teamName: String): Flow<List<Task>>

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
            SELECT sessions.id FROM tasks
            JOIN teams ON tasks.teamId = teams.name
            JOIN sessions ON sessions.teamId = teams.id AND sessions.role = tasks.executorId
            WHERE tasks.id = :id
        """
    )
    suspend fun executorSessionId(id: String): Long?

    @Query("UPDATE tasks SET executorId = :member WHERE id = :id")
    suspend fun markAsInProgress(id: Long, member: Member)

    @Query("UPDATE tasks SET isOpen = 0 WHERE id = :id")
    suspend fun markAsDone(id: Long)
}
