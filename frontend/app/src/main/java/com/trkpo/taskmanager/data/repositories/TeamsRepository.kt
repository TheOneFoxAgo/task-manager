package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.dao.TeamWithRoleIsAdmin
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Team
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class TeamsRepository @Inject constructor(
    val teamDao: TeamDao
) {
    fun list(): Flow<List<TeamWithRoleIsAdmin>> = teamDao.list()
    suspend fun teamExistsForServer(serverId: Long): Boolean = teamDao.teamExistsForServer(serverId)
    suspend fun create(
        serverId: Long,
        name: String,
        description: String?,
        members: List<Member>?,
    ): Long {
        teamDao.create(Team(
            id = 0,
            serverId = serverId,
            name = name,
            description = description,
            members = members,
        ))
        return teamDao.id(name)
    }
    suspend fun delete(id: Long) {
        teamDao.delete(id)
    }
}
