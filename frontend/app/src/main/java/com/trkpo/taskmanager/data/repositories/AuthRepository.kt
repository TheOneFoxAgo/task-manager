package com.trkpo.taskmanager.data.repositories

import javax.inject.Inject

class AuthRepository @Inject constructor() {
    suspend fun loginByLink(link: String, password: String) {
    }
    suspend fun adminLogin(link: String, login: String, password: String) {
        TODO()
    }
}
