package com.trkpo.taskmanager.data.local

import androidx.room3.withWriteTransaction
import com.trkpo.taskmanager.data.database.Database
import com.trkpo.taskmanager.data.database.model.LocalAdmin
import com.trkpo.taskmanager.data.network.requests.AdminLoginRequest
import com.trkpo.taskmanager.data.network.requests.LoginByLinkRequest
import com.trkpo.taskmanager.data.network.responses.LoginByLinkResponse
import com.trkpo.taskmanager.data.network.services.AuthService
import com.trkpo.taskmanager.data.repositories.AdminRepository
import com.trkpo.taskmanager.data.security.EncryptionManager
import com.trkpo.taskmanager.data.security.toSHA256hex
import javax.inject.Inject

class RoomAuthService @Inject constructor(
    private val db: Database,
    private val admins: AdminRepository,
    private val encryption: EncryptionManager,
) : AuthService {
    override suspend fun adminLogin(server: String, request: AdminLoginRequest) {
        require(server.isNotBlank() && request.login.isNotBlank() && request.password.length in 8..64)
        val digest = toSHA256hex(request.password)
        db.withWriteTransaction {
            val stored = db.localDao().admin(server)
            if (stored == null) {
                val secret = encryption.encrypt(digest)
                db.localDao().insert(LocalAdmin(server, request.login, secret.cipherText, secret.iv))
            } else {
                require(stored.login == request.login && encryption.decrypt(stored.password, stored.iv) == digest) {
                    "Invalid administrator credentials"
                }
            }
            admins.create(server, request.login, request.password)
        }
    }

    override suspend fun loginByLink(server: String, token: String, request: LoginByLinkRequest): LoginByLinkResponse =
        db.withWriteTransaction {
            require(request.password.length in 8..64)
            val dao = db.localDao()
            val member = requireNotNull(dao.invitedMember(server, toSHA256hex(token))) { "Invalid invitation" }
            val digest = toSHA256hex(request.password)
            if (member.password == null) {
                val secret = encryption.encrypt(digest)
                dao.update(member.copy(password = secret.cipherText, iv = secret.iv))
            } else {
                require(encryption.decrypt(member.password, requireNotNull(member.iv)) == digest) { "Invalid password" }
            }
            LoginByLinkResponse(dao.team(member.teamId).name, member.name)
        }
}
