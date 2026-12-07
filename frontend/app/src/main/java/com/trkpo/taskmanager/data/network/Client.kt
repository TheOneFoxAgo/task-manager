package com.trkpo.taskmanager.data.network

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.security.EncryptionManager
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64

class Client @Inject constructor(
    private val http: OkHttpClient,
    private val sessionDao: SessionDao,
    private val adminDao: AdminDao,
    private val encryptionManager: EncryptionManager,
) {
    suspend inline fun <reified I, reified O> sessionRequest(
        sessionId: Long,
        url: String,
        method: String,
        body: I,
    ): O = Json.decodeFromString(
        sessionRequestRaw(
            sessionId, url, method,
            Json.encodeToString(body)
        )
    )

    suspend inline fun <reified O> sessionRequest(
        sessionId: Long,
        url: String,
        method: String,
    ): O = Json.decodeFromString(
        sessionRequestRaw(
            sessionId, url, method, null
        )
    )

    suspend inline fun <reified I, reified O> adminRequest(
        serverId: Long,
        url: String,
        method: String,
        body: I,
    ): O = Json.decodeFromString(
        adminRequestRaw(
            serverId, url, method,
            Json.encodeToString(body)
        )
    )

    suspend inline fun <reified O> adminRequest(
        serverId: Long,
        url: String,
        method: String,
    ): O = Json.decodeFromString(
        adminRequestRaw(
            serverId, url, method, null
        )
    )

    suspend inline fun <reified I, reified O> makeRequest(
        server: String,
        url: String,
        method: String,
        body: I? = null,
        headers: Headers = Headers.headersOf(),
    ): O = Json.decodeFromString(
        makeRequestRaw(
            server, url, method,
            body?.let { Json.encodeToString(it) },
            headers
        )
    )

    suspend fun sessionRequestRaw(
        sessionId: Long,
        url: String,
        method: String,
        body: String?,
    ): String {
        val credentials = sessionDao.credentials(sessionId)
        val password = encryptionManager.decrypt(credentials.password, credentials.iv)
        return makeRequestRaw(
            credentials.server,
            url,
            method,
            body,
            authHeader(
                credentials.role,
                password,
            )
        )
    }

    suspend fun adminRequestRaw(
        serverId: Long,
        url: String,
        method: String,
        body: String?,
    ): String {
        val credentials = adminDao.credentials(serverId)
        val password = encryptionManager.decrypt(credentials.password, credentials.iv)
        return makeRequestRaw(
            credentials.server,
            url,
            method,
            body,
            authHeader(
                credentials.login,
                password,
            )
        )
    }

    suspend fun makeRequestRaw(
        server: String,
        url: String,
        method: String,
        body: String?,
        headers: Headers = Headers.headersOf(),
    ): String {
        val url = server.toHttpUrl()
            .newBuilder()
            .addPathSegments(url)
            .build()
        val request = Request(
            url = url,
            body = body?.toRequestBody(JSON),
            method = method,
            headers = headers
        )
        val res = awaitResponse(request)
        return res.ifBlank {"{}"}
    }

    private suspend fun awaitResponse(request: Request) = suspendCancellableCoroutine { cont ->
        http.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response.body.string())
            }
        })
    }

    private fun authHeader(login: String, password: String): Headers =
        Headers.headersOf(
            "Authorization",
            "Basic ${Base64.encode("${login}:${password}".toByteArray())}"
        )

    companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
