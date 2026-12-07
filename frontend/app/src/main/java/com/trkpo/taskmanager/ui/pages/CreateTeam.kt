package com.trkpo.taskmanager.ui.pages

import com.trkpo.taskmanager.ui.text
import com.trkpo.taskmanager.ui.UiError
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.data.network.requests.TeamCreateRequest
import com.trkpo.taskmanager.ui.components.TaskManagerAppBar
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme
import com.trkpo.taskmanager.ui.viewmodels.CreateTeamViewModel
import kotlinx.coroutines.flow.first

@Composable
fun CreateTeam(
    onBack: () -> Unit,
    viewmodel: CreateTeamViewModel,
) {
    val uiState by viewmodel.uiState.collectAsStateWithLifecycle(listOf())
    val status by viewmodel.status.collectAsStateWithLifecycle()
    LaunchedEffect(status) { if (status == CreateTeamViewModel.Status.Created) onBack() }
    CreateTeamRender(
        servers = uiState,
        onCreate = viewmodel::createTeam,
        status = status,
        onBack = onBack
    )
}

@Composable
fun CreateTeamRender(
    servers: List<String>,
    onCreate: (String, TeamCreateRequest) -> Unit,
    onBack: () -> Unit,
    status: CreateTeamViewModel.Status = CreateTeamViewModel.Status.Ready,
) {
    var serverIdx: Int? by remember { mutableStateOf(null) }
    val server = rememberTextFieldState(
        serverIdx?.let { servers[it] } ?: stringResource(R.string.choose_server)
    )
    var serversExpanded by remember { mutableStateOf(false) }

    val name = rememberTextFieldState()
    val description = rememberTextFieldState()
    val creator = rememberTextFieldState()
    val members = remember {
        mutableStateMapOf(
            0 to TextFieldState()
        )
    }
    var formError by remember { mutableStateOf<UiError?>(null) }
    val keys by remember {
        derivedStateOf { members.keys.toList() }
    }
    var lastMemberKey: Int by remember { mutableIntStateOf(0) }

    LaunchedEffect(members[lastMemberKey]) {
        snapshotFlow {
            members[lastMemberKey]?.text?.toString() ?: ""
        }.first { it.isNotBlank() }
        members[lastMemberKey + 1] = TextFieldState()
        lastMemberKey += 1
    }

    Scaffold(
        topBar = {
            TaskManagerAppBar(
                stringResource(R.string.login_as_admin),
                onBack,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val selectedServer = servers.getOrNull(serverIdx ?: -1)
                    val teamName = name.text.toString().trim()
                    val creatorName = creator.text.toString().trim()
                    if (selectedServer == null || teamName.isBlank() || creatorName.isBlank()) {
                        formError = UiError.Local.RequiredTeamFields
                    } else {
                        formError = null
                        onCreate(
                            selectedServer,
                            TeamCreateRequest(
                                name = teamName,
                                description = description.text.toString(),
                                members = (members.values.map { it.text.toString().trim() } + creatorName)
                                    .filter { it.isNotBlank() }.toSet(),
                                creatorName = creatorName
                            )
                        )
                    }
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(if (status == CreateTeamViewModel.Status.Saving) stringResource(R.string.saving)
                        else stringResource(R.string.create_new_team))
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        val error = formError ?: (status as? CreateTeamViewModel.Status.Failed)?.message
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
        ) {
            if (error != null) Text(error.text(), color = MaterialTheme.colorScheme.error)
            ExposedDropdownMenuBox(
                expanded = serversExpanded,
                onExpandedChange = { serversExpanded = it }
            ) {
                TextField(
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    state = server,
                    readOnly = true,
                    label = { Text(stringResource(R.string.server)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(serversExpanded) },
                    colors = ExposedDropdownMenuDefaults.textFieldColors()
                )
                ExposedDropdownMenu(
                    onDismissRequest = { serversExpanded = false },
                    expanded = serversExpanded
                ) {
                    servers.forEachIndexed { index, link ->
                        SelectableDropdownMenuItem(
                            shapes = MenuDefaults.itemShape(index, servers.size),
                            text = { Text(link, style = MaterialTheme.typography.bodyLarge) },
                            selected = index == serverIdx,
                            onClick = {
                                server.setTextAndPlaceCursorAtEnd(link)
                                serverIdx = index
                                serversExpanded = false
                            },
                            selectedLeadingIcon = {
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                    contentDescription = null,
                                )
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                        )
                    }
                }
            }

            TextField(
                state = name,
                label = { Text(stringResource(R.string.team_name)) }
            )
            TextField(
                state = description,
                label = { Text(stringResource(R.string.team_description)) },
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = 3
                )
            )
            TextField(
                state = creator,
                label = { Text(stringResource(R.string.creator_name)) }
            )
            LazyColumn {
                items(
                    items = keys,
                    key = { it },
                ) { key ->
                    val member = members[key]!!
                    TextField(
                        state = member,
                        label = { Text(stringResource(R.string.member_name)) },
                        trailingIcon = {
                            IconButton(onClick = {
                                if (keys.size > 1) {
                                    members.remove(key)
                                }
                            }) {
                                Icon(
                                    painterResource(R.drawable.ic_cancel),
                                    contentDescription = stringResource(R.string.remove_member)
                                )
                            }
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewCreateTeams() {
    TaskManagerTheme {
        CreateTeamRender(
            servers = listOf("https://example.com", "https://another.com"),
            onCreate = { _, _ -> },
            onBack = {},
        )
    }
}
