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

    @Query("""SELECT t.* FROM tasks t JOIN local_task_teams link ON link.taskId = t.id
              JOIN sessions s ON s.teamId = link.teamId WHERE s.id = :sessionId AND t.isOpen = 1""")
    fun open(sessionId: Long): Flow<List<Task>>

    @Query(
        """
        SELECT t.* FROM tasks t JOIN local_task_teams link ON link.taskId = t.id
        JOIN sessions s ON s.teamId = link.teamId AND s.role = t.executorId
        WHERE t.isOpen = 0
        """
    )
    fun done(): Flow<List<Task>>

    @Query(
        """
        SELECT t.* FROM tasks t JOIN local_task_teams link ON link.taskId = t.id
        JOIN sessions s ON s.teamId = link.teamId AND s.role = t.executorId
        WHERE t.isOpen = 1
        """
    )
    fun inProgress(): Flow<List<Task>>

    @Query(
        """
            SELECT s.id FROM tasks t JOIN local_task_teams link ON link.taskId = t.id
            JOIN sessions s ON s.teamId = link.teamId AND s.role = t.executorId
            WHERE t.id = :id
        """
    )
    suspend fun executorSession(id: String): Long?

    @Query("UPDATE tasks SET executorId = :member WHERE id = :id")
    suspend fun markAsInProgress(id: Long, member: Member)

    @Query("UPDATE tasks SET isOpen = 0 WHERE id = :id")
    suspend fun markAsDone(id: Long)
}
