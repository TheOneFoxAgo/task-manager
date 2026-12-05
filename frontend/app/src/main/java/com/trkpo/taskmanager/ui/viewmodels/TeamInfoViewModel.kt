package com.trkpo.taskmanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trkpo.taskmanager.data.database.model.Team
import com.trkpo.taskmanager.data.repositories.MembersRepository
import com.trkpo.taskmanager.data.repositories.SessionRepository
import com.trkpo.taskmanager.data.repositories.TeamsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TeamInfoViewModel @Inject constructor(
    val sessionRepository: SessionRepository,
    val teamsRepository: TeamsRepository,
    val membersRepository: MembersRepository,
) : ViewModel() {
    private val _inviteState = MutableStateFlow<Invite?>(null)
    fun uiState(sessionId: Long): Flow<UiState> = combine(
        _inviteState,
        teamInfo(sessionId),
    ) { invite, team ->
        UiState(invite, team)
    }

    fun renameMember(
        team: Team,
        oldName: String,
        newName: String,
    ) {
        viewModelScope.launch { membersRepository.renameMember(team, oldName, newName) }
    }

    fun removeMember(team: Team, name: String) {
        viewModelScope.launch { membersRepository.removeMember(team, name) }
    }

    fun resetPassword(team: Team, name: String) {
        viewModelScope.launch { membersRepository.resetPassword(team, name) }
    }

    fun generateInvite(team: Team, name: String) {
        _inviteState.value = Invite.Loading
        viewModelScope.launch {
            val link = membersRepository.generateInvite(team, name)
            if (_inviteState.value == Invite.Loading) {
                _inviteState.value = Invite.Done(link)
            }
        }
    }

    fun releaseInvite() {
        _inviteState.value = null
    }

    private fun teamInfo(sessionId: Long): Flow<Team> = flow {
        val teamId = sessionRepository.team(sessionId)
        emitAll(
            teamsRepository.get(teamId).map {
                if (it.members == null) {
                    viewModelScope.launch { membersRepository.loadMembers(sessionId, it) }
                }
                it
            }
        )
    }


    data class UiState(
        val invite: Invite?,
        val team: Team?,
    )

    sealed interface Invite {
        object Loading : Invite
        data class Done(val link: String) : Invite
    }
}
