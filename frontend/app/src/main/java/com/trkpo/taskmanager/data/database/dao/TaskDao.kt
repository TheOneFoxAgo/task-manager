package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun create(task: Task)

    @Update
    suspend fun update(vararg tasks: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("SELECT * FROM tasks WHERE isOpen = 1 AND localTeamId = (SELECT teamId FROM sessions WHERE id = :sessionId)")
    fun open(sessionId: Long): Flow<List<Task>>

    @Query(
        """
        SELECT * FROM tasks WHERE isOpen = 0 AND executorId IN (
            SELECT role FROM sessions WHERE sessions.teamId = tasks.localTeamId
        )
        """
    )
    fun done(): Flow<List<Task>>

    @Query(
        """
        SELECT * FROM tasks WHERE isOpen = 1 AND executorId IN (
            SELECT role FROM sessions WHERE sessions.teamId = tasks.localTeamId
        )
        """
    )
    fun inProgress(): Flow<List<Task>>

    @Query(
        """
            SELECT sessions.id FROM tasks
            JOIN sessions ON sessions.teamId = tasks.localTeamId AND sessions.role = tasks.executorId
            WHERE tasks.id = :id
        """
    )
    suspend fun executorSession(id: String): Long?

    @Query("UPDATE tasks SET executorId = :member WHERE id = :id")
    suspend fun markAsInProgress(id: Long, member: Member)

    @Query("UPDATE tasks SET isOpen = 0 WHERE id = :id")
    suspend fun markAsDone(id: Long)
}
