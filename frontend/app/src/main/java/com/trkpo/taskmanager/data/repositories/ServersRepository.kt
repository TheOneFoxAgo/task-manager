package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.ServerDao
import com.trkpo.taskmanager.data.database.dao.ServerWithIsAdmin
import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.model.Server
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ServersRepository @Inject constructor(
    val adminDao: AdminDao,
    val teamDao: TeamDao,
    val serversDao: ServerDao,
) {
    fun list(): Flow<List<ServerWithIsAdmin>> = serversDao.list()

    suspend fun create(server: String): Long {
        serversDao.create(Server(0, server))
        return serversDao.id(server)!!
    }

    suspend fun hasAdmin(server: String): Boolean = serversDao.hasAdmin(server)
    suspend fun delete(serverId: Long): Unit = serversDao.delete(serverId)
}
