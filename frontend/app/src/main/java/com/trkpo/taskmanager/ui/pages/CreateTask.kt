package com.trkpo.taskmanager.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.data.network.requests.TaskCreateRequest
import com.trkpo.taskmanager.ui.components.TaskManagerAppBar
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme
import com.trkpo.taskmanager.ui.viewmodels.CreateTaskViewModel

@Composable
fun CreateTask(
    sessionId: Long,
    onBack: () -> Unit,
    viewModel: CreateTaskViewModel,
) {
    val uiState by viewModel.uiState(sessionId).collectAsStateWithLifecycle(null)
    CreateTaskRender(
        uiState = uiState,
        onCreate = {
            viewModel.createTask(sessionId, it)
            onBack()
        },
        onBack = onBack
    )
}

@Composable
fun CreateTaskRender(
    uiState: CreateTaskViewModel.UiState?,
    onCreate: (TaskCreateRequest) -> Unit,
    onBack: () -> Unit,
) {
    val topBar = @Composable {
        TaskManagerAppBar(
            title = stringResource(R.string.new_task),
            onBack = onBack,
        )
    }
    if (uiState == null) {
        Scaffold(
            topBar = topBar,
        ) { paddingValues -> CircularProgressIndicator(Modifier.padding(paddingValues)) }
    } else {
        val team = uiState.team
        val members = uiState.members
        val name = rememberTextFieldState()
        val description = rememberTextFieldState()
        val checked = remember(members) {
            List(members.size) { false }.toMutableStateList()
        }
        Scaffold(
            topBar = topBar,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        onCreate(
                            TaskCreateRequest(
                                teamId = team,
                                title = name.text.toString(),
                                description = description.text.toString(),
                                assigneeIds = members.filterIndexed { index, _ -> checked[index] }
                            )
                        )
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
                        Text(stringResource(R.string.create_new_task))
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(paddingValues + PaddingValues(all = 32.dp))
            ) {
                TextField(
                    state = name,
                    label = { Text(stringResource(R.string.task_name)) }
                )
                TextField(
                    state = description,
                    label = { Text(stringResource(R.string.task_description)) },
                    lineLimits = TextFieldLineLimits.MultiLine(
                        minHeightInLines = 3
                    )
                )
                HorizontalDivider(Modifier.padding(16.dp))
                Text(
                    stringResource(R.string.executors) + ":",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.Start)
                )
                members.forEachIndexed { index, member ->
                    MemberCard(
                        member = member,
                        checked = checked[index],
                        onCheckedChange = { checked[index] = it },
                    )
                }
            }
        }
    }
}

@Composable
fun MemberCard(
    member: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (checked)
            MaterialTheme.colorScheme.primaryContainer
        else
            MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(16.dp))
            Text(member, Modifier.weight(1f))
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Preview
@Composable
fun PreviewMemberCard() {
    TaskManagerTheme {
        Column {
            MemberCard(
                member = "Admin",
                checked = true,
                onCheckedChange = {},
                modifier = Modifier,
            )
            MemberCard(
                member = "Not admin",
                checked = false,
                onCheckedChange = {},
                modifier = Modifier,
            )
        }

    }
}

@Preview
@Composable
fun PreviewCreateTask() {
    TaskManagerTheme {
        CreateTaskRender(
            uiState = CreateTaskViewModel.UiState(
                team = "Example",
                members = listOf(
                    "First", "Second", "Third"
                ),
            ),
            onCreate = {},
            onBack = {}
        )
    }
}
