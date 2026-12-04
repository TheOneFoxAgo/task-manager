package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.database.dao.ServerWithIsAdmin
import com.trkpo.taskmanager.data.repositories.AuthRepository
import com.trkpo.taskmanager.data.repositories.ServersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServersViewModel @Inject constructor(
    val serversRepository: ServersRepository,
    val authRepository: AuthRepository,
) : ViewModel() {
    fun list(): Flow<List<ServerWithIsAdmin>> = serversRepository.list()
    fun logout(serverId: Long) {
        viewModelScope.launch { authRepository.adminLogout(serverId) }
    }
}
