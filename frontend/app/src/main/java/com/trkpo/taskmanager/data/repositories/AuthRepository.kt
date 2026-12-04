package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.network.requests.AdminLoginRequest
import com.trkpo.taskmanager.data.network.requests.LoginByLinkRequest
import com.trkpo.taskmanager.data.network.services.AuthService
import com.trkpo.taskmanager.data.security.EncryptionManager
import java.security.MessageDigest
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val adminRepository: AdminRepository,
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
        return sessionRepository.create(
           server = server,
           role = response.memberName,
           teamName = response.teamName,
           description = null,
           members = null,
           password = password
       )
    }

    suspend fun adminLogin(server: String, login: String, password: String) {
        authService.adminLogin(server, AdminLoginRequest(login, password))
        adminRepository.create(server, login, password)
    }

    suspend fun sessionLogout(sessionId: Long) {
        sessionRepository.delete(sessionId)
    }

    suspend fun adminLogout(serverId: Long) {
        adminRepository.delete(serverId)
    }
}
