package com.trkpo.taskmanager.data.repositories

import androidx.room3.withWriteTransaction
import com.trkpo.taskmanager.data.database.Database
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Team
import com.trkpo.taskmanager.data.network.requests.MemberChangeNameRequest
import com.trkpo.taskmanager.data.network.services.TeamsService
import javax.inject.Inject

class MembersRepository @Inject constructor(
    private val db: Database,
    val serversRepository: ServersRepository,
    val teamsService: TeamsService,
) {
    suspend fun loadMembers(sessionId: Long, team: Team) = db.withWriteTransaction {
        val members = teamsService.members(sessionId, team.name)
        val updatedTeam = team.copy(members = members.map { Member(it.name) })
        db.teamDao().update(updatedTeam)
    }

    suspend fun renameMember(team: Team, oldName: String, newName: String) {
        teamsService.changeMember(team.serverId, team.name, oldName, MemberChangeNameRequest(newName))
    }

    suspend fun removeMember(team: Team, name: String) {
        teamsService.deleteMember(team.serverId, team.name, name)
    }

    suspend fun resetPassword(team: Team, name: String) {
        teamsService.resetPassword(team.serverId, team.name, name)
    }

    suspend fun generateInvite(team: Team, name: String): String {
        val token = teamsService.createInviteLink(team.serverId, team.name, name).token
        val server = serversRepository.link(team.serverId)
        return "$server/$token"
    }
}
