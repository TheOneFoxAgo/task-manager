package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.dao.TeamWithRoleIsAdmin
import com.trkpo.taskmanager.data.database.model.Team
import com.trkpo.taskmanager.data.network.requests.TeamCreateRequest
import com.trkpo.taskmanager.data.network.services.TeamsService
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class TeamsRepository @Inject constructor(
    private val teamDao: TeamDao,
    private val teamsService: TeamsService,
    private val serversRepository: ServersRepository,
) {
    fun list(): Flow<List<TeamWithRoleIsAdmin>> = teamDao.list()
    fun get(teamId: Long): Flow<Team> = teamDao.get(teamId)

    suspend fun create(
        server: String,
        request: TeamCreateRequest
    ) {
        val serverId = serversRepository.id(server)!!
        teamsService.create(serverId, request)
    }
}
