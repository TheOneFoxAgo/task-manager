package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.repositories.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminLoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = Channel<UiState>(Channel.BUFFERED)
    val uiState: Flow<UiState> = _uiState.receiveAsFlow()
    fun login(server: String, login: String, password: String) {
        viewModelScope.launch {
            try {
                _uiState.send(UiState.Waiting)
                authRepository.adminLogin(server, login, password)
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
