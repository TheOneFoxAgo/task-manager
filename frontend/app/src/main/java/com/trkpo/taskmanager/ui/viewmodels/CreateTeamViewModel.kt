package com.trkpo.taskmanager.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.network.requests.TeamCreateRequest
import com.trkpo.taskmanager.data.repositories.ServersRepository
import com.trkpo.taskmanager.data.repositories.TeamsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateTeamViewModel @Inject constructor(
    serversRepository: ServersRepository,
    val teamsRepository: TeamsRepository,
) : ViewModel() {
    val uiState: Flow<List<String>> = serversRepository.links().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = listOf()
    )

    fun createTeam(server: String, request: TeamCreateRequest) {
        viewModelScope.launch {
            try {
                teamsRepository.create(server, request)
            } catch (e: Exception) {
                Log.e("CreateTeamViewModel::createTeam", "Failed to create team", e)
            }
        }
    }
}
