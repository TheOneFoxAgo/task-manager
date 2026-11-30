package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.database.model.Member
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    fun create(task: Task)

    @Update
    fun update(vararg tasks: Task)

    @Delete
    fun delete(task: Task)

    @Query("SELECT * FROM tasks WHERE isOpen = 1")
    fun open(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE isOpen = 0")
    fun done(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE executorId = :member")
    fun inProgress(member: Member): Flow<List<Task>>

    @Query("UPDATE tasks SET executorId = :member WHERE id = :id")
    fun markAsInProgress(id: Int, member: Member)

    @Query("UPDATE tasks SET isOpen = 0 WHERE id = :id")
    fun markAsDone(id: Int)
}
