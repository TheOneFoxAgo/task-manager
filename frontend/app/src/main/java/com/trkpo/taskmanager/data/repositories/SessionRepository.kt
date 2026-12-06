package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.model.Session
import com.trkpo.taskmanager.data.security.EncryptionManager
import com.trkpo.taskmanager.data.security.toSHA256hex
import javax.inject.Inject

class SessionRepository @Inject constructor(
    private val sessionDao: SessionDao,
    private val teamDao: TeamDao,
    private val servers: ServersRepository,
    private val encryptionManager: EncryptionManager,
) {
    suspend fun create(server: String, role: String, teamName: String, password: String): Long {
        val serverId = requireNotNull(servers.id(server))
        val teamId = requireNotNull(teamDao.id(serverId, teamName))
        sessionDao.findId(teamId, role)?.let { return it }
        val encrypted = encryptionManager.encrypt(toSHA256hex(password))
        return sessionDao.create(Session(0, teamId, role, encrypted.cipherText, encrypted.iv))
    }

    suspend fun delete(id: Long) = sessionDao.delete(id)

    suspend fun team(sessionId: Long): Long = sessionDao.teamId(sessionId)
    suspend fun role(sessionId: Long): String = sessionDao.role(sessionId)
    suspend fun findForTeam(teamId: Long): Long = sessionDao.findForTeam(teamId)
}
