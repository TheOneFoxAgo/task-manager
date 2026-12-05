package com.trkpo.taskmanager.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Team
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme
import com.trkpo.taskmanager.ui.viewmodels.TeamInfoViewModel

@Composable
fun TeamInfo(
    sessionId: Long,
    teamId: Long,
    onBack: () -> Unit,
    viewModel: TeamInfoViewModel,
) {
    val uiState by viewModel.uiState(sessionId, teamId).collectAsStateWithLifecycle(
        TeamInfoViewModel.UiState(null, null)
    )
    TeamInfoRender(
        uiState,
        onRemove = viewModel::removeMember,
        onRename = viewModel::renameMember,
        onReset = viewModel::resetPassword,
        onInvite = viewModel::generateInvite,
        onCancelInvite = viewModel::releaseInvite,
        onBack = onBack,
    )
}

@Composable
fun TeamInfoRender(
    uiState: TeamInfoViewModel.UiState,
    onRemove: (Team, String) -> Unit,
    onRename: (Team, String, String) -> Unit,
    onReset: (Team, String) -> Unit,
    onInvite: (Team, String) -> Unit,
    onCancelInvite: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.back_button)
                        )
                    }

                },
                title = {
                    Text(
                        stringResource(R.string.team_info),
                        textAlign = TextAlign.Center
                    )
                }
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        val team = uiState.team
        if (team != null) {
            var oldName: String? by remember { mutableStateOf(null) }
            if (uiState.invite != null) {
                Dialog(
                    onDismissRequest = onCancelInvite
                ) {
                    InviteDialog(uiState.invite)
                }
            }
            if (oldName != null) {
                Dialog(
                    onDismissRequest = { oldName = null }
                ) {
                    RenameDialog { newName ->
                        onRename(team, oldName!!, newName)
                    }
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        innerPadding
                                + PaddingValues(horizontal = 40.dp, vertical = 20.dp)
                    )
            ) {
                Text(
                    stringResource(R.string.team_name) + ":",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    team.name,
                    style = MaterialTheme.typography.headlineMedium,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                Text(
                    stringResource(R.string.team_description),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    team.description ?: "",
                    style = MaterialTheme.typography.bodyLarge
                    )
                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                Text(
                    stringResource(R.string.team_members),
                    style = MaterialTheme.typography.titleLarge,
                    )
                if (team.members != null) {
                    LazyColumn(Modifier.padding(start = 16.dp)) {
                        items(team.members.size, key = { team.members[it].name }) {
                            val name = team.members[it].name
                            MemberCard(
                                name,
                                onRemove = { onRemove(team, name) },
                                onRename = { oldName = name },
                                onReset = { onReset(team, name) },
                                onInvite = { onInvite(team, name) },
                                modifier = Modifier
                            )
                        }
                    }
                }
            }
        } else {
            CircularProgressIndicator()
        }

    }
}

@Composable
fun MemberCard(
    name: String,
    onRemove: () -> Unit,
    onRename: () -> Unit,
    onReset: () -> Unit,
    onInvite: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.weight(1f))
        Box {
            IconButton(
                onClick = {
                    expanded = true
                }
            ) {
                Icon(
                    painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.member_actions_description)
                )
            }
            DropdownMenu(
                expanded,
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.member_action_remove)) },
                    onClick = onRemove
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.member_action_rename)) },
                    onClick = onRename
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.member_action_reset)) },
                    onClick = onReset
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.member_action_invite)) },
                    onClick = onInvite
                )
            }
        }
    }
}

@Composable
fun InviteDialog(
    invite: TeamInfoViewModel.Invite,
) {
    Card {
        Box(Modifier.padding(16.dp)) {
            when (invite) {
                is TeamInfoViewModel.Invite.Done -> Column {
                    Text(
                        stringResource(R.string.invitation_link),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            invite.link,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }

                is TeamInfoViewModel.Invite.Loading -> CircularProgressIndicator()
            }
        }
    }
}


@Composable
fun RenameDialog(
    onConfirm: (String) -> Unit,
) {
    Card {
        Column(Modifier.padding(16.dp)) {
            val newName = rememberTextFieldState()
            Text(
                stringResource(R.string.new_name),
                style = MaterialTheme.typography.titleMedium
            )
            TextField(state = newName)
            Spacer(Modifier.height(8.dp))
            Button(
                modifier = Modifier.align(Alignment.End),
                onClick = {
                    onConfirm(newName.text.toString())
                }
            ) {
                Text(
                    stringResource(R.string.member_action_rename)
                )
            }
        }
    }
}

@Preview
@Composable
fun PreviewTeamInfoPage() {
    TaskManagerTheme {
        TeamInfoRender(
            uiState = TeamInfoViewModel.UiState(
                null, Team(
                    id = 0,
                    name = "Team name",
                    description = "Somewhat long description",
                    serverId = 0,
                    members = listOf(
                        Member("First"),
                        Member("Second"),
                        Member("Third"),
                    )
                )
            ),
            onRemove = { _, _ -> },
            onRename = { _, _, _ -> },
            onReset = { _, _ -> },
            onInvite = { _, _ -> },
            onCancelInvite = {},
            onBack = {}
        )
    }
}

@Preview
@Composable
fun PreviewInviteDialog() {
    TaskManagerTheme {
        Column {
            InviteDialog(TeamInfoViewModel.Invite.Done("https://link.com"))
            InviteDialog(TeamInfoViewModel.Invite.Loading)
        }
    }
}

@Preview
@Composable
fun PreviewRenameDialog() {
    TaskManagerTheme {
        Column {
            RenameDialog { }
        }
    }
}
