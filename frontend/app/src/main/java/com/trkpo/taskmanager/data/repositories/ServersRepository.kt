package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.ServerDao
import com.trkpo.taskmanager.data.database.dao.ServerWithIsAdmin
import com.trkpo.taskmanager.data.database.dao.TeamDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ServersRepository @Inject constructor(
    val adminDao: AdminDao,
    val teamDao: TeamDao,
    val serversDao: ServerDao,
) {
    fun list(): Flow<List<ServerWithIsAdmin>> = serversDao.list()
    suspend fun logout(serverId: Long) {
        adminDao.delete(serverId)
        if (!teamDao.teamExistsForServer(serverId)) {
            serversDao.delete(serverId)
        }
    }
}
