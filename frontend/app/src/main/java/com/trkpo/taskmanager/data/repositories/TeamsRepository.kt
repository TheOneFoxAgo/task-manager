package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.dao.TeamWithRoleIsAdmin
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Team
import com.trkpo.taskmanager.data.network.requests.TeamCreateRequest
import com.trkpo.taskmanager.data.network.services.TeamsService
import com.trkpo.taskmanager.data.network.MissingCredentials
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class TeamsRepository @Inject constructor(
    private val teamDao: TeamDao,
    private val adminDao: AdminDao,
    private val teamsService: TeamsService,
    private val serversRepository: ServersRepository,
) {
    fun list(): Flow<List<TeamWithRoleIsAdmin>> = teamDao.list()
    fun get(teamId: Long): Flow<Team> = teamDao.get(teamId)

    suspend fun create(
        server: String,
        request: TeamCreateRequest
    ) {
        val serverId = checkNotNull(serversRepository.id(server))
        val adminLogin = adminDao.credentials(serverId)?.login ?: throw MissingCredentials(admin = true)
        val response = teamsService.create(serverId, request)
        teamDao.saveCreatedTeam(
            Team(
                id = 0,
                name = response.name,
                description = response.description,
                serverId = serverId,
                members = request.members.map { Member(it) }
            ),
            request.creatorName,
            adminLogin
        )
    }

    suspend fun addRemote(
        server: String,
        name: String,
        description: String?,
        members: List<Member>?,
    ): Long {
        val serverId = serversRepository.addRemote(server)
        teamDao.create(
            Team(
                id = 0,
                serverId = serverId,
                name = name,
                description = description,
                members = members,
            )
        )
        return teamDao.id(name, serverId)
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
