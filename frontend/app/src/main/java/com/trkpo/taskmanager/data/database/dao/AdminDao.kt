package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import com.trkpo.taskmanager.data.database.model.Admin
import kotlinx.coroutines.flow.Flow

@Dao
interface AdminDao {
    @Insert
    suspend fun create(admin: Admin)

    @Delete(entity = Admin::class)
    suspend fun delete(serverId: ServerId)

    @Query("""
        SELECT servers.link AS server, admin.login, admin.password
        FROM admin JOIN teams ON admin.serverId = teams.serverId
        JOIN servers ON servers.id = admin.serverId
        WHERE servers.id = :serverId
        """)
    suspend fun credentials(serverId: Long): AdminCredentials
}

data class ServerId(val serverId: Long)
data class AdminCredentials(
    val server: String,
    val login: String,
    val password: String
)
