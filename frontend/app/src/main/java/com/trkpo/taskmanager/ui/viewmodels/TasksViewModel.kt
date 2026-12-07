package com.trkpo.taskmanager.ui.viewmodels

import com.trkpo.taskmanager.ui.UiError
import com.trkpo.taskmanager.ui.toUiError
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.network.ApiHttpException
import com.trkpo.taskmanager.data.repositories.SessionRepository
import com.trkpo.taskmanager.data.repositories.TasksRepository
import com.trkpo.taskmanager.data.repositories.TeamsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val tasksRepository: TasksRepository,
    private val teamsRepository: TeamsRepository,
) : ViewModel() {
    fun uiState(sessionId: Long): Flow<UiState?> = flow {
        val member = Member(sessionRepository.role(sessionId))

        val team = teamsRepository.get(sessionRepository.team(sessionId)).first()

        emitAll(
            tasksRepository.relevant(team.name, member).map {
                UiState(
                    creator = member,
                    tasks = it,
                )
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    private val _error = MutableStateFlow<UiError?>(null)
    val error = _error.asStateFlow()

    private val _refreshError = MutableStateFlow<UiError?>(null)
    val refreshError = _refreshError.asStateFlow()

    suspend fun refresh(sessionId: Long) {
        try {
            val team = teamsRepository.get(sessionRepository.team(sessionId)).first()
            tasksRepository.refresh(sessionId, team.name)
            _refreshError.value = null
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _refreshError.value = error.toUiError()
        }
    }

    fun delete(sessionId: Long, taskId: String) = runTaskAction {
        tasksRepository.delete(sessionId, taskId)
    }

    private val takingTasks = mutableSetOf<String>()

    fun take(sessionId: Long, taskId: String) {
        if (!takingTasks.add(taskId)) return
        runTaskAction {
            try {
                tasksRepository.take(sessionId, taskId)
            } finally {
                takingTasks.remove(taskId)
            }
        }
    }

    private fun runTaskAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _error.value = error.toUiError()
            }
        }
    }

    data class UiState(
        val creator: Member,
        val tasks: List<Task>,
    )
}
