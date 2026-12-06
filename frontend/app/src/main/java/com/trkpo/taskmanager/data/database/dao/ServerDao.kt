package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.trkpo.taskmanager.data.database.model.Server
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun create(server: Server)

    @Query("DELETE FROM servers WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT link FROM servers WHERE id = :id")
    suspend fun link(id: Long): String?

    @Query("SELECT link FROM servers")
    fun links(): Flow<List<String>>

    @Query("SELECT id FROM servers WHERE link = :link")
    suspend fun id(link: String): Long?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM servers JOIN admin ON servers.id = admin.serverId
            WHERE servers.id = :id
        )
        """
    )
    suspend fun hasAssociatedAdmins(id: Long): Boolean

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM servers JOIN teams ON servers.id = teams.serverId
            WHERE servers.id = :id
        )
        """
    )
    suspend fun hasAssociatedTeams(id: Long): Boolean

    @Query(
        """
        SELECT id, link,
        EXISTS(SELECT 1 FROM admin WHERE admin.serverId = servers.id) as isAdmin
        FROM servers
    """
    )
    fun list(): Flow<List<ServerWithIsAdmin>>
}

data class ServerWithIsAdmin(
    val id: Long,
    val link: String,
    val isAdmin: Boolean,
)

