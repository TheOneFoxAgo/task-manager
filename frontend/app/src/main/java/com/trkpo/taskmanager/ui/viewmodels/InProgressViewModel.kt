package com.trkpo.taskmanager.ui.viewmodels

import com.trkpo.taskmanager.ui.UiError
import com.trkpo.taskmanager.ui.toUiError
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.repositories.TasksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InProgressViewModel @Inject constructor(
    private val tasksRepository: TasksRepository,
) : ViewModel() {
    val uiState: Flow<List<Task>?> =
        tasksRepository.inProgress()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    private val _error = MutableStateFlow<UiError?>(null)
    val error = _error.asStateFlow()
    private val pending = mutableSetOf<String>()

    fun reject(id: String) = update(id) { tasksRepository.reject(id) }

    fun markAsDone(id: String) = update(id) { tasksRepository.markAsDone(id) }

    private fun update(id: String, action: suspend () -> Unit) {
        if (!pending.add(id)) return
        viewModelScope.launch {
            _error.value = null
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _error.value = error.toUiError()
            } finally {
                pending.remove(id)
            }
        }
    }
}
