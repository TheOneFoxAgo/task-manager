package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.repositories.TasksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InProgressViewModel @Inject constructor(
    val tasksRepository: TasksRepository,
) : ViewModel() {
    val uiState: Flow<List<Task>?> =
        tasksRepository.inProgress()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    fun reject(id: String) {
        viewModelScope.launch {
            tasksRepository.reject(id)
        }
    }

    fun markAsDone(id: String) {
        viewModelScope.launch {
            tasksRepository.markAsDone(id)
        }
    }
}
