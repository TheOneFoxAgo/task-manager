package com.trkpo.taskmanager.data.network.services

import com.trkpo.taskmanager.data.network.requests.MemberChangeNameRequest
import com.trkpo.taskmanager.data.network.requests.MemberCreateRequest
import com.trkpo.taskmanager.data.network.requests.TeamCreateRequest
import com.trkpo.taskmanager.data.network.responses.InviteTokenResponse
import com.trkpo.taskmanager.data.network.responses.MemberResponse
import com.trkpo.taskmanager.data.network.responses.TeamResponse

interface TeamsService {
    suspend fun create(serverId: Long, request: TeamCreateRequest): TeamResponse
    suspend fun members(sessionId: Long, team: String): List<MemberResponse>
    suspend fun createMember(
        serverId: Long,
        team: String,
        member: String,
        request: MemberCreateRequest
    ): MemberResponse

    suspend fun changeMember(
        serverId: Long,
        team: String,
        member: String,
        request: MemberChangeNameRequest
    ): MemberResponse

    suspend fun deleteMember(serverId: Long, team: String, member: String)
    suspend fun resetPassword(serverId: Long, team: String, member: String)
    suspend fun createInviteLink(serverId: Long, team: String, member: String): InviteTokenResponse
}
