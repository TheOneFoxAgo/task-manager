package com.trkpo.taskmanager.ui.viewmodels

import com.trkpo.taskmanager.ui.UiError
import com.trkpo.taskmanager.ui.toUiError
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.network.requests.TeamCreateRequest
import com.trkpo.taskmanager.data.repositories.ServersRepository
import com.trkpo.taskmanager.data.repositories.TeamsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateTeamViewModel @Inject constructor(
    serversRepository: ServersRepository,
    private val teamsRepository: TeamsRepository,
) : ViewModel() {
    val uiState: Flow<List<String>> = serversRepository.links().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = listOf()
    )

    private val _status = MutableStateFlow<Status>(Status.Ready)
    val status = _status.asStateFlow()

    fun createTeam(server: String, request: TeamCreateRequest) {
        if (_status.value == Status.Saving || _status.value == Status.Created) return
        _status.value = Status.Saving
        viewModelScope.launch {
            try {
                teamsRepository.create(server, request)
                _status.value = Status.Created
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _status.value = Status.Failed(error.toUiError())
            }
        }
    }

    sealed interface Status {
        data object Ready : Status
        data object Saving : Status
        data object Created : Status
        data class Failed(val message: UiError) : Status
    }
}
