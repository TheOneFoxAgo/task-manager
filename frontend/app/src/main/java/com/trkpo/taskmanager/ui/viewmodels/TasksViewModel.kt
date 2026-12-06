package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.repositories.SessionRepository
import com.trkpo.taskmanager.data.repositories.TasksRepository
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
class TasksViewModel @Inject constructor(
    val sessionRepository: SessionRepository,
    val tasksRepository: TasksRepository,
) : ViewModel() {
    fun uiState(sessionId: Long): Flow<UiState?> = flow {
        val member = Member(sessionRepository.role(sessionId))

        emitAll(
            tasksRepository.relevant(sessionId, member).map {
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

    fun delete(sessionId: Long, taskId: String) {
        viewModelScope.launch {
            tasksRepository.delete(sessionId, taskId)
        }
    }

    fun take(sessionId: Long, taskId: String) {
        viewModelScope.launch {
            tasksRepository.take(sessionId, taskId)
        }
    }

    data class UiState(
        val creator: Member,
        val tasks: List<Task>,
    )
}
