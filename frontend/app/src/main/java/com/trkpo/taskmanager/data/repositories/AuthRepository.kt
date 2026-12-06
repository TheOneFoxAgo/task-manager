package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.network.requests.AdminLoginRequest
import com.trkpo.taskmanager.data.network.requests.LoginByLinkRequest
import com.trkpo.taskmanager.data.network.services.AuthService
import androidx.room3.withWriteTransaction
import com.trkpo.taskmanager.data.database.Database
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val adminRepository: AdminRepository,
    private val db: Database,
    private val authService: AuthService,
) {
    suspend fun loginByLink(link: String, password: String): Long = db.withWriteTransaction {
        val delimiter = link.indexOfLast { c -> c == '/' }
        if (delimiter == -1) {
            throw IllegalArgumentException("Invalid link")
        }
        val server = link.substring(0, delimiter)
        val token = link.substring(delimiter + 1)
        val response = authService.loginByLink(server, token, LoginByLinkRequest(password))
        sessionRepository.create(
            server = server,
            role = response.memberName,
            teamName = response.teamName,
            password = password
        )
    }

    suspend fun adminLogin(server: String, login: String, password: String) {
        authService.adminLogin(server, AdminLoginRequest(login, password))
    }

    suspend fun sessionLogout(sessionId: Long) {
        sessionRepository.delete(sessionId)
    }

    suspend fun adminLogout(serverId: Long) {
        adminRepository.delete(serverId)
    }
}
