package com.trkpo.taskmanager.data.repositories

import android.util.Log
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
            return
        }
        Log.d("DEBUG", "After check")
        val encrypted = encryptionManager.encrypt(toSHA256hex(password))
        Log.d("DEBUG", "After encryption")
        val serverId = serversRepository.addRemote(server)
        Log.d("DEBUG", "After addRemote")
        adminDao.create(Admin(serverId, login, encrypted.cipherText, encrypted.iv))
        Log.d("DEBUG", "After create")
    }

    suspend fun delete(serverId: Long) {
        adminDao.delete(serverId)
        serversRepository.tryDelete(serverId)
    }
}
