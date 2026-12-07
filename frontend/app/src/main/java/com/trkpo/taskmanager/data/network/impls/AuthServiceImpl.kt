package com.trkpo.taskmanager.data.network.impls

import com.trkpo.taskmanager.data.network.Client
import com.trkpo.taskmanager.data.network.requests.AdminLoginRequest
import com.trkpo.taskmanager.data.network.requests.LoginByLinkRequest
import com.trkpo.taskmanager.data.network.responses.LoginByLinkResponse
import com.trkpo.taskmanager.data.network.services.AuthService
import javax.inject.Inject

class AuthServiceImpl @Inject constructor(
    val client: Client
) : AuthService {
    override suspend fun adminLogin(server: String, request: AdminLoginRequest): Unit =
        client.makeRequest(
            server = server,
            url = "auth/admin/login",
            method = "POST",
            body = request
        )

    override suspend fun loginByLink(
        server: String,
        token: String,
        request: LoginByLinkRequest
    ): LoginByLinkResponse =
        client.makeRequest(
            server = server,
            url = "auth/invite/${token}",
            method = "POST",
            body = request
        )
}
