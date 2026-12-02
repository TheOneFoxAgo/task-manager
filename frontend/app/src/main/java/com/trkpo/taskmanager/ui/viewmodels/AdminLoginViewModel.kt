package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminLoginViewModel @Inject constructor(): ViewModel() {
    private val _uiState = Channel<UiState>(Channel.BUFFERED)
    val uiState: Flow<UiState> = _uiState.receiveAsFlow()
    fun login(link: String, login: String, password: String) {
        viewModelScope.launch {
            try {
                _uiState.send(UiState.Waiting)
                // TODO: войти как администратор
                _uiState.send(UiState.Done)
            } catch (e: Exception) {
                _uiState.send(UiState.Init)
            }
        }
    }
    enum class UiState {
        Init, Waiting, Done
    }
}
