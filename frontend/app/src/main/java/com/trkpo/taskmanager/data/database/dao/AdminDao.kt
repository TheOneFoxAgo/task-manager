package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.trkpo.taskmanager.data.database.model.Admin

@Dao
interface AdminDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun create(admin: Admin)

    @Query("SELECT EXISTS(SELECT 1 FROM admin WHERE serverId = :serverId)")
    suspend fun hasCredentials(serverId: Long): Boolean

    @Query("DELETE FROM admin WHERE serverId = :serverId")
    suspend fun delete(serverId: Long)

    @Query(
        """
        SELECT servers.link AS server, admin.login,
        admin.password AS password, admin.iv AS iv
        FROM admin JOIN servers ON servers.id = admin.serverId
        WHERE servers.id = :serverId
        """
    )
    suspend fun credentials(serverId: Long): AdminCredentials?
}

class AdminCredentials(
    val server: String,
    val login: String,
    val password: ByteArray,
    val iv: ByteArray
)
