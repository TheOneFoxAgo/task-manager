package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.model.Admin
import com.trkpo.taskmanager.data.security.EncryptionManager
import com.trkpo.taskmanager.data.security.toSHA256hex
import javax.inject.Inject

class AdminRepository @Inject constructor(
    private val adminDao: AdminDao,
    private val serversRepository: ServersRepository,
    private val encryptionManager: EncryptionManager,
) {
    suspend fun create(
        server: String,
        login: String,
        password: String,
    ) {
        if (serversRepository.hasAssociatedAdmins(server)) {
            throw IllegalArgumentException("Can't login to the same server twice")
        }
        val encrypted = encryptionManager.encrypt(toSHA256hex(password))
        val serverId = serversRepository.addRemote(server)
        adminDao.create(Admin(serverId, login, encrypted.cipherText, encrypted.iv))
    }

    suspend fun delete(serverId: Long) {
        adminDao.delete(serverId)
        serversRepository.tryDelete(serverId)
    }
}
