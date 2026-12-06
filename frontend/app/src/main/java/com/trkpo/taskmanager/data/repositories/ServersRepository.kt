package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.ServerDao
import com.trkpo.taskmanager.data.database.dao.ServerWithIsAdmin
import com.trkpo.taskmanager.data.database.model.Server
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ServersRepository @Inject constructor(
    private val serversDao: ServerDao,
) {
    fun list(): Flow<List<ServerWithIsAdmin>> = serversDao.list()
    fun links(): Flow<List<String>> = serversDao.links()
    suspend fun id(link: String): Long? = serversDao.id(link)
    suspend fun link(id: Long): String? = serversDao.link(id)
    suspend fun addRemote(server: String): Long {
        serversDao.create(Server(0, server))
        return serversDao.id(server)!!
    }

    suspend fun hasAssociatedAdmins(server: String): Boolean {
        val serverId = serversDao.id(server) ?: return false
        return serversDao.hasAssociatedAdmins(serverId)
    }

    suspend fun tryDelete(serverId: Long) {
        if (
            serversDao.hasAssociatedTeams(serverId) ||
            serversDao.hasAssociatedAdmins(serverId)
        ) {
            return
        }
        serversDao.delete(serverId)
    }
}
