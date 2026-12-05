package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.database.dao.TeamWithRoleIsAdmin
import com.trkpo.taskmanager.data.repositories.AuthRepository
import com.trkpo.taskmanager.data.repositories.TeamsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TeamsViewModel @Inject constructor(
    val teamsRepository: TeamsRepository,
    val authRepository: AuthRepository,
) : ViewModel() {
    fun list(): Flow<List<TeamWithRoleIsAdmin>> = teamsRepository.list()
    fun logout(sessionId: Long) = viewModelScope.launch {
        authRepository.sessionLogout(sessionId)
    }
}
