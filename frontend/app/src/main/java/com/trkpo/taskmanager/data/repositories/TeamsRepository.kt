package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.dao.TeamWithRoleIsAdmin
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Team
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class TeamsRepository @Inject constructor(
    private val teamDao: TeamDao,
    private val serversRepository: ServersRepository,
) {
    fun list(): Flow<List<TeamWithRoleIsAdmin>> = teamDao.list()
    fun get(teamId: Long): Flow<Team> = teamDao.get(teamId)
    suspend fun create(
        server: String,
        name: String,
        description: String?,
        members: List<Member>?,
    ): Long {
        val serverId = serversRepository.create(server)
        teamDao.create(
            Team(
                id = 0,
                serverId = serverId,
                name = name,
                description = description,
                members = members,
            )
        )
        return teamDao.id(name)
    }

    suspend fun tryDelete(id: Long) {
        if (teamDao.hasAssociatedRoles(id)) {
            return
        }
        val serverId = teamDao.serverId(id)
        teamDao.delete(id)
        serversRepository.tryDelete(serverId)
    }
}
