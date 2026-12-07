package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Team
import com.trkpo.taskmanager.data.network.requests.MemberChangeNameRequest
import com.trkpo.taskmanager.data.network.services.TeamsService
import javax.inject.Inject

class MembersRepository @Inject constructor(
    val teamDao: TeamDao,
    val serversRepository: ServersRepository,
    val teamsService: TeamsService,
) {
    suspend fun loadMembers(sessionId: Long, team: Team) {
        val members = teamsService.members(sessionId, team.name)
        val updatedTeam = team.copy(members = members.map { Member(it.name) })
        teamDao.update(updatedTeam)
    }

    suspend fun renameMember(team: Team, oldName: String, newName: String) {
        team.members ?: throw IllegalStateException("Team should have loaded members list")
        val oldMemberIdx = team.members.indexOf(Member(oldName))
        if (oldMemberIdx == -1) {
            throw IllegalArgumentException(
                "Team members list should contain $oldName"
            )
        }
        val response = teamsService.changeMember(
            team.serverId,
            team.name,
            oldName,
            MemberChangeNameRequest(newName)
        )
        val newMembersList = team.members.toMutableList()
        newMembersList[oldMemberIdx] = Member(response.name)
        val updatedTeam = team.copy(members = newMembersList)
        teamDao.update(updatedTeam)
    }

    suspend fun removeMember(team: Team, name: String) {
        team.members ?: throw IllegalStateException("Team should have loaded members list")
        val oldMemberIdx = team.members.indexOf(Member(name))
        if (oldMemberIdx == -1) {
            throw IllegalArgumentException(
                "Team members list should contain $name"
            )
        }
        teamsService.deleteMember(
            team.serverId,
            team.name,
            name,
        )
        val newMembersList = team.members.toMutableList()
        newMembersList.removeAt(oldMemberIdx)
        val updatedTeam = team.copy(members = newMembersList)
        teamDao.update(updatedTeam)
    }

    suspend fun resetPassword(team: Team, name: String) {
        teamsService.resetPassword(team.serverId, team.name, name)
    }

    suspend fun generateInvite(team: Team, name: String): String {
        val server = checkNotNull(serversRepository.link(team.serverId)) { "Сервер команды не найден" }
        val token = teamsService.createInviteLink(team.serverId, team.name, name).token
        return "${server.trimEnd('/')}/$token"
    }
}
