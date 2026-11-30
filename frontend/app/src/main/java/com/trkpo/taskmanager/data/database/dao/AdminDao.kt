package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import com.trkpo.taskmanager.data.database.model.Admin
import kotlinx.coroutines.flow.Flow

interface AdminDao {
    @Insert
    fun create(admin: Admin)

    @Delete(entity = Admin::class)
    fun delete(serverId: ServerId)

    @Query("SELECT * FROM admin WHERE serverId = :serverId")
    fun credentials(serverId: Int): Flow<Admin>
}

data class ServerId(val serverId: Int);
