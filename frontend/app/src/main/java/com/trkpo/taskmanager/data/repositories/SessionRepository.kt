package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Session
import com.trkpo.taskmanager.data.security.EncryptionManager
import com.trkpo.taskmanager.data.security.toSHA256hex
import javax.inject.Inject

class SessionRepository @Inject constructor(
    private val sessionDao: SessionDao,
    private val teamsRepository: TeamsRepository,
    private val encryptionManager: EncryptionManager
) {
    suspend fun create(
        server: String,
        role: String,
        teamName: String,
        description: String?,
        members: List<Member>?,
        password: String
    ): Long {
        val teamId = teamsRepository.addRemote(
            server = server,
            name = teamName,
            description = description,
            members = members,
        )
        val encrypted = encryptionManager.encrypt(toSHA256hex(password))
        val sessionId = sessionDao.create(
            Session(
                0,
                teamId,
                role,
                encrypted.cipherText,
                encrypted.iv
            )
        )
        return sessionId
    }

    suspend fun delete(id: Long) {
        val teamId = sessionDao.teamId(id)
        sessionDao.delete(id)
        teamsRepository.tryDelete(teamId)
    }

    suspend fun team(sessionId: Long): Long = sessionDao.teamId(sessionId)
    suspend fun role(sessionId: Long): String = sessionDao.role(sessionId)
    suspend fun findForTeam(teamId: Long): Long = sessionDao.findForTeam(teamId)
}
