package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.repositories.SessionRepository
import com.trkpo.taskmanager.data.repositories.TasksRepository
import com.trkpo.taskmanager.data.repositories.TeamsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateTaskViewModel @Inject constructor(
    val sessionRepository: SessionRepository,
    val teamsRepository: TeamsRepository,
    val tasksRepository: TasksRepository
) : ViewModel() {
    fun uiState(sessionId: Long): Flow<UiState?> = flow {
        val teamId = sessionRepository.team(sessionId)
        emitAll(
            teamsRepository.get(teamId).map { team ->
                UiState(
                    team = team.name,
                    members = team.members?.map { it.name } ?: listOf()
                )
            }
        )
    }.stateIn(
        viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun createTask(sessionId: Long, request: TaskCreateRequest) {
        viewModelScope.launch { tasksRepository.create(sessionId, request) }
    }

    data class UiState(
        val members: List<String>,
        val team: String,
    )
}
