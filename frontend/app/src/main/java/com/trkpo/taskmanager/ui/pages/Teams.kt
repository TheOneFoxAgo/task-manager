package com.trkpo.taskmanager.ui.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.data.database.dao.TeamWithRoleIsAdmin
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme
import com.trkpo.taskmanager.ui.viewmodels.TeamsViewModel

@Composable
fun Teams(
    onCreateNewTeam: () -> Unit,
    onInfoTransition: (Long) -> Unit,
    onBack: () -> Unit,
    viewModel: TeamsViewModel,
) {
    val uiState by viewModel.list().collectAsStateWithLifecycle(listOf())
    TeamsRender(
        uiState,
        onCreateNewTeam = onCreateNewTeam,
        onInfoTransition = onInfoTransition,
        onLogout = viewModel::logout,
        onBack = onBack,
    )
}

@Composable
fun TeamsRender(
    uiState: List<TeamWithRoleIsAdmin>,
    onCreateNewTeam: () -> Unit,
    onInfoTransition: (Long) -> Unit,
    onLogout: (Long) -> Unit,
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
                        stringResource(R.string.teams),
                        textAlign = TextAlign.Center
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNewTeam
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_plus),
                        contentDescription = null
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.create_new_team))
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(innerPadding + PaddingValues(16.dp))
                .fillMaxWidth()
        ) {
            items(
                count = uiState.size,
                key = { idx -> uiState[idx].roleId }
            ) { idx ->
                val teamWithRole = uiState[idx]
                TeamCard(
                    name = teamWithRole.name,
                    description = teamWithRole.description ?: "",
                    role = teamWithRole.role,
                    isAdmin = teamWithRole.isAdmin,
                    onInfoTransition = { onInfoTransition(teamWithRole.teamId) },
                    onLogout = { onLogout(teamWithRole.roleId) },
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun TeamCard(
    name: String,
    description: String,
    role: String,
    isAdmin: Boolean,
    onInfoTransition: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (isAdmin)
            MaterialTheme.colorScheme.primaryContainer
        else
            MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            FilledIconButton(
                onClick = onLogout,
                modifier = Modifier.padding(8.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.team_logout_description),
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize)
                )
            }

            Column(Modifier
                .weight(1f)
                .padding(vertical = 8.dp)) {
                Text(
                    role,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    name,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    description,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            IconButton(onClick = onInfoTransition) {
                Icon(
                    painterResource(R.drawable.ic_forward),
                    contentDescription = stringResource(R.string.goto_teams_description),
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
            }
        }
    }
}

@Preview
@Composable
fun PreviewTeams() {
    TaskManagerTheme {
        TeamsRender(
            uiState = listOf(
                TeamWithRoleIsAdmin(
                    roleId = 0,
                    role = "First",
                    teamId = 0,
                    name = "Test",
                    description = null,
                    isAdmin = false,
                ),
                TeamWithRoleIsAdmin(
                    roleId = 1,
                    role = "Second",
                    teamId = 0,
                    name = "Test",
                    description = null,
                    isAdmin = false,
                ),
                TeamWithRoleIsAdmin(
                    roleId = 2,
                    role = "Admin",
                    teamId = 1,
                    name = "Long name",
                    description = "Extremely long and unnecessary description",
                    isAdmin = true,
                ),
            ),
            onBack = {},
            onLogout = {},
            onCreateNewTeam = {},
            onInfoTransition = {},
        )
    }

}
