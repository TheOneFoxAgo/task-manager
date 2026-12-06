package com.trkpo.taskmanager.data.local

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import com.trkpo.taskmanager.data.database.Database
import com.trkpo.taskmanager.data.database.model.*
import com.trkpo.taskmanager.data.network.requests.*
import com.trkpo.taskmanager.data.network.responses.*
import com.trkpo.taskmanager.data.network.services.TeamsService
import com.trkpo.taskmanager.data.security.toSHA256hex
import java.util.UUID
import javax.inject.Inject

class RoomTeamsService @Inject constructor(private val db: Database) : TeamsService {
    private val dao get() = db.localDao()

    private suspend fun managedTeam(serverId: Long, name: String): Team {
        require(db.serverDao().hasAssociatedAdmins(serverId)) { "Administrator login required" }
        return requireNotNull(dao.team(serverId, name)) { "Team not found" }
    }

    private suspend fun requireMember(team: Team, name: String) =
        requireNotNull(dao.member(team.id, name)) { "Member not found" }

    private suspend fun refreshMembers(team: Team) {
        db.teamDao().update(team.copy(members = dao.members(team.id).map { Member(it.name) }))
    }

    override suspend fun create(serverId: Long, request: TeamCreateRequest) = db.withWriteTransaction {
        require(db.serverDao().hasAssociatedAdmins(serverId)) { "Administrator login required" }
        require(request.name.length in 1..100 && (request.description?.length ?: 0) <= 2000)
        val names = request.members
        require(names.size in 1..100 && request.creatorName in names && names.all { it.length in 1..100 })
        val team = Team(0, request.name, request.description, serverId, names.sorted().map(::Member))
        val id = db.teamDao().create(team)
        require(id != -1L) { "Team name already exists" }
        val admin = db.adminDao().credentials(serverId)
        for (name in names) {
            dao.insert(LocalMember(teamId = id, name = name))
        }
        db.sessionDao().create(Session(0, id, request.creatorName, admin.password, admin.iv))
        TeamResponse(team.name, team.description, true, names.size)
    }

    override suspend fun members(sessionId: Long, team: String) = db.withReadTransaction {
        val actor = requireNotNull(dao.sessionMember(sessionId)) { "Invalid session" }
        require(dao.team(actor.teamId).name == team)
        dao.members(actor.teamId).map { MemberResponse(it.name) }
    }

    override suspend fun createMember(serverId: Long, team: String, member: String, request: MemberCreateRequest) =
        db.withWriteTransaction {
            val target = managedTeam(serverId, team)
            require(request.name.length in 1..100)
            dao.insert(LocalMember(teamId = target.id, name = request.name))
            refreshMembers(target)
            MemberResponse(request.name)
        }

    override suspend fun changeMember(serverId: Long, team: String, member: String, request: MemberChangeNameRequest) =
        db.withWriteTransaction {
            val target = managedTeam(serverId, team)
            val role = requireMember(target, member)
            require(request.name.length in 1..100)
            dao.update(role.copy(name = request.name))
            db.sessionDao().rename(target.id, member, request.name)
            val old = Member(member)
            val new = Member(request.name)
            for (task in dao.tasks(target.id)) {
                if (task.creatorId == old || task.executorId == old || old in task.assigneesIds) {
                    db.taskDao().update(task.copy(
                        creatorId = if (task.creatorId == old) new else task.creatorId,
                        executorId = if (task.executorId == old) new else task.executorId,
                        assigneesIds = task.assigneesIds.map { if (it == old) new else it },
                        updatedAt = today(),
                    ))
                }
            }
            refreshMembers(target)
            MemberResponse(request.name)
        }

    override suspend fun deleteMember(serverId: Long, team: String, member: String) {
        db.withWriteTransaction {
            val target = managedTeam(serverId, team)
            val role = requireMember(target, member)
            val removed = Member(member)
            for (task in dao.tasks(target.id)) {
                if (task.creatorId == removed) {
                    dao.detachTask(task.id)
                    db.taskDao().delete(task)
                } else if (task.executorId == removed || removed in task.assigneesIds) {
                    db.taskDao().update(task.copy(
                        executorId = task.executorId?.takeUnless { it == removed },
                        assigneesIds = task.assigneesIds - removed,
                        updatedAt = today(),
                    ))
                }
            }
            db.sessionDao().revoke(target.id, member)
            dao.deleteNotifications(role.id)
            dao.deleteInvites(role.id)
            dao.deleteMember(role.id)
            refreshMembers(target)
        }
    }

    override suspend fun resetPassword(serverId: Long, team: String, member: String) {
        db.withWriteTransaction {
            val role = requireMember(managedTeam(serverId, team), member)
            dao.update(role.copy(password = null, iv = null))
            db.sessionDao().revoke(role.teamId, role.name)
        }
    }

    override suspend fun createInviteLink(serverId: Long, team: String, member: String) = db.withWriteTransaction {
        val role = requireMember(managedTeam(serverId, team), member)
        val token = UUID.randomUUID().toString()
        dao.insert(LocalInvite(toSHA256hex(token), role.id))
        InviteTokenResponse(token)
    }
}
