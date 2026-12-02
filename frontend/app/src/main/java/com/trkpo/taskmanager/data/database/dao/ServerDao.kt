package com.trkpo.taskmanager.data.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.trkpo.taskmanager.data.database.model.Server
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerDao {
    @Upsert(entity = Server::class)
    suspend fun add(link: Link)

    @Query("SELECT link FROM servers WHERE id = :id")
    suspend fun link(id: Long): String

    @Query("""
        SELECT id, link,
        (id IN (SELECT serverId FROM admin)) as isAdmin
        FROM servers
    """)
    suspend fun list(): Flow<List<ServerWithIsAdmin>>
}

data class Link(
    val link: String
)

data class ServerWithIsAdmin(
    val id: Long,
    val link: String,
    val isAdmin: Boolean,
)

