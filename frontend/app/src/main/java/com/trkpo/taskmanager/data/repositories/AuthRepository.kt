package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.database.model.Admin
import com.trkpo.taskmanager.data.database.model.Session
import com.trkpo.taskmanager.data.network.requests.AdminLoginRequest
import com.trkpo.taskmanager.data.network.requests.LoginByLinkRequest
import com.trkpo.taskmanager.data.network.services.AuthService
import com.trkpo.taskmanager.data.security.EncryptionRepository
import java.security.MessageDigest
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val encryptionRepository: EncryptionRepository,
    private val serversRepository: ServersRepository,
    private val teamsRepository: TeamsRepository,
    private val sessionDao: SessionDao,
    private val adminDao: AdminDao,
    private val authService: AuthService,
) {
    suspend fun loginByLink(link: String, password: String): Long {
        val delimiter = link.indexOfLast { c -> c == '/' }
        if (delimiter == -1) {
            throw IllegalArgumentException("Invalid link")
        }
        val server = link.substring(0, delimiter)
        val token = link.substring(delimiter + 1)
        val response = authService.loginByLink(server, token, LoginByLinkRequest(password))
        val serverId = serversRepository.create(server)
        val teamId = teamsRepository.create(
            serverId = serverId,
            name = response.teamName,
            description = null,
            members = null,
        )
        val encrypted = encryptionRepository.encrypt(toSHA256hex(password))
        val sessionId = sessionDao.create(
            Session(
                0,
                teamId,
                response.memberName,
                encrypted.cipherText,
                encrypted.iv
            )
        )
        return sessionId
    }

    suspend fun adminLogin(server: String, login: String, password: String) {
        authService.adminLogin(server, AdminLoginRequest(login, password))
        if (serversRepository.hasAdmin(server)) {
            throw IllegalArgumentException("Can't login to the same server twice")
        }
        val serverId = serversRepository.create(server)
        val encrypted = encryptionRepository.encrypt(toSHA256hex(password))
        adminDao.create(Admin(serverId, login, encrypted.cipherText, encrypted.iv))
    }

    suspend fun sessionLogout(sessionId: Long) {
        val teamId = sessionDao.teamId(sessionId)
        sessionDao.delete(sessionId)
        if (sessionDao.sessionExistsForTeam(teamId)) {
            teamsRepository.delete(teamId)
        }
    }

    suspend fun adminLogout(serverId: Long) {
        adminDao.delete(serverId)
        if (!teamsRepository.teamExistsForServer(serverId)) {
            serversRepository.delete(serverId)
        }
    }

    private fun toSHA256hex(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(text.toByteArray())
        return hash.toHexString()
    }
}
