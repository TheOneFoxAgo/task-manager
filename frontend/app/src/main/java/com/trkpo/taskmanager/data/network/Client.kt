package com.trkpo.taskmanager.data.network

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.security.EncryptionManager
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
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

class ApiHttpException(val status: Int, val serverMessage: String?) : IOException("HTTP $status")

class MissingCredentials(val admin: Boolean) : IOException()

@Serializable
private data class ApiError(val message: String? = null)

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
        query: Map<String, String> = emptyMap(),
    ): O = Json.decodeFromString(
        sessionRequestRaw(
            sessionId, url, method,
            Json.encodeToString(body), query
        )
    )

    suspend inline fun <reified O> sessionRequest(
        sessionId: Long,
        url: String,
        method: String,
        query: Map<String, String> = emptyMap(),
    ): O = Json.decodeFromString(
        sessionRequestRaw(
            sessionId, url, method, null, query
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
        query: Map<String, String> = emptyMap(),
    ): String {
        val credentials = sessionDao.credentials(sessionId) ?: throw MissingCredentials(admin = false)
        val password = encryptionManager.decrypt(credentials.password, credentials.iv)
        return makeRequestRaw(
            credentials.server,
            url,
            method,
            body,
            authHeader(
                credentials.login,
                password,
            ),
            query
        )
    }

    suspend fun adminRequestRaw(
        serverId: Long,
        url: String,
        method: String,
        body: String?,
    ): String {
        val credentials = adminDao.credentials(serverId) ?: throw MissingCredentials(admin = true)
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
        query: Map<String, String> = emptyMap(),
    ): String {
        val requestUrl = server.toHttpUrl()
            .newBuilder()
            .addPathSegments(url)
            // Encode names as query parameters, including spaces, & and #.
            .apply { query.forEach { (name, value) -> addQueryParameter(name, value) } }
            .build()
        val request = Request(
            url = requestUrl,
            body = body?.toRequestBody(JSON)
                ?: if (method == "POST") ByteArray(0).toRequestBody() else null,
            method = method,
            headers = headers
        )
        val res = awaitResponse(request)
        return res.ifBlank {"{}"}
    }

    private suspend fun awaitResponse(request: Request) = suspendCancellableCoroutine { cont ->
        val call = http.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    try {
                        if (it.isSuccessful) {
                            cont.resume(it.body.string())
                        } else {
                            val message = runCatching {
                                errorJson.decodeFromString<ApiError>(it.peekBody(4096).string()).message
                            }.getOrNull()
                            cont.resumeWithException(ApiHttpException(it.code, message))
                        }
                    } catch (error: IOException) {
                        cont.resumeWithException(error)
                    }
                }
            }
        })
    }

    private fun authHeader(login: String, password: String): Headers =
        Headers.headersOf(
            "Authorization",
            "Basic ${Base64.encode("${login}:${password}".toByteArray())}"
        )

    companion object {
        private val errorJson = Json { ignoreUnknownKeys = true }
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
