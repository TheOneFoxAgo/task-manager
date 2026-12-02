package com.trkpo.taskmanager.data.network.services

import com.trkpo.taskmanager.data.network.requests.AdminLoginRequest
import com.trkpo.taskmanager.data.network.requests.LoginByLinkRequest
import com.trkpo.taskmanager.data.network.responses.LoginByLinkResponse

interface AuthService {
    suspend fun adminLogin(server: String, request: AdminLoginRequest)
    suspend fun loginByLink(
        server: String,
        token: String,
        request: LoginByLinkRequest
    ): LoginByLinkResponse
}
