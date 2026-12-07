package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.repositories.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginByLinkViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {
    private val _uiState: MutableStateFlow<UiState> = MutableStateFlow(UiState.Init)
    val uiState: Flow<UiState> = _uiState
    fun login(link: String, password: String) {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Waiting
                val id = auth.loginByLink(link, password)
                _uiState.value = UiState.Done(id)
            } catch (_: Exception) {
                _uiState.value = UiState.Init
            }
        }
    }

    sealed interface UiState {
        object Init : UiState
        object Waiting : UiState
        data class Done(val id: Long) : UiState
    }

}
