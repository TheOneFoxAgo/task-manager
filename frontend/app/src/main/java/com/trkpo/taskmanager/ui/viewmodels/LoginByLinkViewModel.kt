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
class LoginByLinkViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {
    private val _uiState = Channel<UiState>(Channel.BUFFERED)
    val uiState: Flow<UiState> = _uiState.receiveAsFlow()
    fun login(link: String, password: String) {
        viewModelScope.launch {
            try {
                _uiState.send(UiState.Waiting)
                val id = auth.loginByLink(link, password)
                _uiState.send(UiState.Done(id))
            } catch (_: Exception) {
                _uiState.send(UiState.Init)
            }
        }
    }

    sealed interface UiState {
        object Init : UiState
        object Waiting : UiState
        data class Done(val id: Long) : UiState
    }

}
