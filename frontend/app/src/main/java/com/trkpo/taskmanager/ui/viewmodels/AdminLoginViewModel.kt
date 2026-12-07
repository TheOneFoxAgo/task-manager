package com.trkpo.taskmanager.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.repositories.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminLoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(UiState.Init)
    val uiState: Flow<UiState> = _uiState
    fun login(server: String, login: String, password: String) {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Waiting
                authRepository.adminLogin(server, login, password)
                _uiState.value = UiState.Done
            } catch (e: Exception) {
                Log.e("AdminLoginViewModel", e.toString())
                _uiState.value = UiState.Init
            }
        }
    }

    enum class UiState {
        Init, Waiting, Done
    }
}
