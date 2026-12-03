package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.ServerDao
import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.model.Admin
import com.trkpo.taskmanager.data.database.model.Server
import com.trkpo.taskmanager.data.database.model.Session
import com.trkpo.taskmanager.data.database.model.Team
import com.trkpo.taskmanager.data.network.requests.AdminLoginRequest
import com.trkpo.taskmanager.data.network.requests.LoginByLinkRequest
import com.trkpo.taskmanager.data.network.services.AuthService
import com.trkpo.taskmanager.data.security.EncryptionRepository
import java.security.MessageDigest
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val encryptionRepository: EncryptionRepository,
    private val serverDao: ServerDao,
    private val teamDao: TeamDao,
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
        serverDao.create(Server(0, server))
        val serverId = serverDao.id(server)!! // just inserted it
        teamDao.create(Team(0, response.teamName, serverId, null))
        val teamId = teamDao.id(response.teamName)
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
        var serverId = serverDao.id(server)
        if (serverId != null) {
            throw IllegalArgumentException("Can't login to the same server twice")
        }
        serverDao.create(Server(0, server))
        serverId = serverDao.id(server)!!
        val encrypted = encryptionRepository.encrypt(toSHA256hex(password))
        adminDao.create(Admin(serverId, login, encrypted.cipherText, encrypted.iv))
    }

    private fun toSHA256hex(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(text.toByteArray())
        return hash.toHexString()
    }
}
