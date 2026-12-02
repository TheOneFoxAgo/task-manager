package com.trkpo.taskmanager.data.network.impls

import com.trkpo.taskmanager.data.network.Client
import com.trkpo.taskmanager.data.network.requests.MemberChangeNameRequest
import com.trkpo.taskmanager.data.network.requests.MemberCreateRequest
import com.trkpo.taskmanager.data.network.requests.TeamCreateRequest
import com.trkpo.taskmanager.data.network.responses.InviteTokenResponse
import com.trkpo.taskmanager.data.network.responses.MemberResponse
import com.trkpo.taskmanager.data.network.responses.TeamResponse
import com.trkpo.taskmanager.data.network.services.TeamsService
import javax.inject.Inject

class TeamsServiceImpl @Inject constructor(
    val client: Client
) : TeamsService {
    override suspend fun create(
        serverId: Long,
        request: TeamCreateRequest
    ): TeamResponse = client.adminRequest(
        serverId,
        url = "teams",
        method = "POST",
        body = request
    )

    override suspend fun members(
        sessionId: Long,
        team: String
    ): List<MemberResponse> = client.sessionRequest(
        sessionId,
        url = "teams/${team}/members",
        method = "GET",
    )

    override suspend fun createMember(
        serverId: Long,
        team: String,
        member: String,
        request: MemberCreateRequest
    ): MemberResponse = client.adminRequest(
        serverId,
        url = "teams/${team}/members",
        method = "POST",
        body = request
    )

    override suspend fun changeMember(
        serverId: Long,
        team: String,
        member: String,
        request: MemberChangeNameRequest
    ): MemberResponse = client.adminRequest(
        serverId,
        url = "teams/${team}/members/${member}",
        method = "PATCH",
        body = request
    )

    override suspend fun deleteMember(
        serverId: Long,
        team: String,
        member: String
    ): Unit = client.adminRequest(
        serverId,
        url = "teams/${team}/members/${member}",
        method = "DELETE",
    )

    override suspend fun resetPassword(
        serverId: Long,
        team: String,
        member: String
    ): Unit = client.adminRequest(
        serverId,
        url = "teams/${team}/members/${member}/password-reset",
        method = "POST",
    )

    override suspend fun createInviteLink(
        serverId: Long,
        team: String,
        member: String
    ): InviteTokenResponse = client.adminRequest(
        serverId,
        url = "teams/${team}/members/${member}/invite",
        method = "POST",
    )
}
