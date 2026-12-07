package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.data.repositories.MembersRepository
import com.trkpo.taskmanager.data.repositories.SessionRepository
import com.trkpo.taskmanager.data.repositories.TasksRepository
import com.trkpo.taskmanager.data.repositories.TeamsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateTaskViewModel @Inject constructor(
    val sessionRepository: SessionRepository,
    val teamsRepository: TeamsRepository,
    val tasksRepository: TasksRepository,
    private val membersRepository: MembersRepository,
) : ViewModel() {
    fun uiState(sessionId: Long): StateFlow<UiState?> = flow {
        val teamFlow = teamsRepository.get(sessionRepository.team(sessionId))
        val team = teamFlow.first()
        try {
            membersRepository.loadMembers(sessionId, team)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            emit(UiState(emptyList(), team.name, "Не удалось загрузить участников. ${error.message.orEmpty()}".trim()))
            return@flow
        }
        emitAll(
            teamFlow.map { team ->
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

    private val _status = MutableStateFlow<Status>(Status.Ready)
    val status = _status.asStateFlow()

    fun createTask(sessionId: Long, request: TaskCreateRequest) {
        if (_status.value == Status.Saving || _status.value == Status.Created) return
        val validationError = when {
            request.title.isBlank() || request.title.length > 100 -> "Укажи название задачи длиной от 1 до 100 символов"
            (request.description?.length ?: 0) > 2000 -> "Описание может содержать до 2000 символов"
            request.assigneeIds.isEmpty() -> "Выбери хотя бы одного получателя"
            else -> null
        }
        if (validationError != null) {
            _status.value = Status.Failed(validationError)
            return
        }
        _status.value = Status.Saving
        viewModelScope.launch {
            try {
                tasksRepository.create(sessionId, request)
                _status.value = Status.Created
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _status.value = Status.Failed(error.message ?: "Не удалось создать задачу")
            }
        }
    }

    sealed interface Status {
        data object Ready : Status
        data object Saving : Status
        data object Created : Status
        data class Failed(val message: String) : Status
    }

    data class UiState(
        val members: List<String>,
        val team: String,
        val memberLoadError: String? = null,
    )
}
