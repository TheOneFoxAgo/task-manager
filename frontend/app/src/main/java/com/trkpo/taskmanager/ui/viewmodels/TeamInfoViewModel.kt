package com.trkpo.taskmanager.ui.viewmodels

import com.trkpo.taskmanager.ui.UiError
import com.trkpo.taskmanager.ui.toUiError
import androidx.lifecycle.ViewModel
import com.trkpo.taskmanager.data.database.dao.AdminDao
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
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

@HiltViewModel
class TeamInfoViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val teamsRepository: TeamsRepository,
    private val membersRepository: MembersRepository,
    private val adminDao: AdminDao,
) : ViewModel() {
    private val _inviteState = MutableStateFlow<Invite?>(null)
    fun uiState(sessionId: Long): Flow<UiState> = combine(
        _inviteState,
        teamInfo(sessionId),
    ) { invite, team ->
        UiState(invite, team, adminDao.hasCredentials(team.serverId))
    }

    fun renameMember(
        team: Team,
        oldName: String,
        newName: String,
    ) {
        runMemberAction { membersRepository.renameMember(team, oldName, newName) }
    }

    fun removeMember(team: Team, name: String) {
        runMemberAction { membersRepository.removeMember(team, name) }
    }

    fun resetPassword(team: Team, name: String) {
        runMemberAction { membersRepository.resetPassword(team, name) }
    }

    fun generateInvite(team: Team, name: String) {
        _inviteState.value = Invite.Loading
        viewModelScope.launch {
            val result = try {
                Invite.Done(membersRepository.generateInvite(team, name))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Invite.Failed(error.toUiError())
            }
            if (_inviteState.value == Invite.Loading) {
                _inviteState.value = result
            }
        }
    }

    private fun runMemberAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _inviteState.value = Invite.Failed(error.toUiError())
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
                    runMemberAction { membersRepository.loadMembers(sessionId, it) }
                }
                it
            }
        )
    }


    data class UiState(
        val invite: Invite?,
        val team: Team?,
        val canManageMembers: Boolean = false,
    )

    sealed interface Invite {
        object Loading : Invite
        data class Done(val link: String) : Invite
        data class Failed(val message: UiError) : Invite
    }
}
