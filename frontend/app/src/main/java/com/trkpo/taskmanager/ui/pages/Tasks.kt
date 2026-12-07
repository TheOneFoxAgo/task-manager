package com.trkpo.taskmanager.ui.pages

import com.trkpo.taskmanager.ui.text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.data.database.model.Member
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.ui.components.TaskCard
import com.trkpo.taskmanager.ui.components.TaskCardDefaults
import com.trkpo.taskmanager.ui.components.TaskManagerAppBar
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme
import com.trkpo.taskmanager.ui.viewmodels.TasksViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate

@Composable
fun Tasks(
    sessionId: Long,
    onBack: () -> Unit,
    onNewTask: () -> Unit,
    onInfoTransition: () -> Unit,
    viewModel: TasksViewModel
) {
    val state = remember(viewModel, sessionId) { viewModel.uiState(sessionId) }
    val uiState by state.collectAsStateWithLifecycle(null)
    val error by viewModel.error.collectAsStateWithLifecycle()
    val refreshError by viewModel.refreshError.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, sessionId, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.refresh(sessionId)
                delay(10_000)
            }
        }
    }
    TasksRender(
        uiState = uiState,
        onDelete = { viewModel.delete(sessionId, it) },
        onTake = { viewModel.take(sessionId, it) },
        onNewTask = onNewTask,
        onInfoTransition = onInfoTransition,
        onBack = onBack,
        error = (error ?: refreshError)?.text()
    )
}

@Composable
fun TasksRender(
    uiState: TasksViewModel.UiState?,
    onDelete: (String) -> Unit,
    onTake: (String) -> Unit,
    onNewTask: () -> Unit,
    onInfoTransition: () -> Unit,
    onBack: () -> Unit,
    error: String? = null,
) {
    Scaffold(
        topBar = {
            TaskManagerAppBar(
                stringResource(R.string.tasks),
                onBack,
                onInfoTransition,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewTask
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
                    Text(stringResource(R.string.create_new_task))
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        if (uiState == null) {
            CircularProgressIndicator(Modifier.padding(innerPadding))
        } else {
            val tasks = uiState.tasks
            val creator = uiState.creator
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(innerPadding),
                contentPadding = PaddingValues(start = 32.dp, top = 32.dp, end = 32.dp, bottom = 96.dp)
            ) {
                if (error != null) item { Text(error) }
                items(items = tasks, key = { it.id }) {
                    TaskCard(
                        name = it.title,
                        description = it.description,
                        isActive = it.executorId == null || it.executorId == creator || it.creatorId == creator,
                        delete = {
                            if (it.creatorId == creator) {
                                TaskCardDefaults.DeleteButton { onDelete(it.id) }
                            }
                        },
                        actions = {
                            if (it.executorId != null) {
                                Text(stringResource(R.string.in_progress))
                            } else if (creator in it.assigneesIds) {
                                Row {
                                    Spacer(Modifier.weight(1f))
                                    TaskCardDefaults.TakeButton { onTake(it.id) }
                                }
                            }
                        }
                    )
                }
            }
        }

    }
}

@Preview
@Composable
fun PreviewTasks() {
    TaskManagerTheme {
        TasksRender(
            uiState = TasksViewModel.UiState(
                creator = Member("creator"),
                tasks = listOf(
                    Task(
                        id = "0",
                        teamId = "team",
                        title = "Name",
                        description = "Description",
                        isOpen = true,
                        creatorId = Member("creator"),
                        assigneesIds = listOf("First", "Second", "Third").map { Member(it) },
                        executorId = null,
                        updatedAt = LocalDate(1, 1, 1)
                    ),
                    Task(
                        id = "1",
                        teamId = "team",
                        title = "Name",
                        description = "Description",
                        isOpen = true,
                        creatorId = Member("creator"),
                        assigneesIds = listOf("First", "Second", "Third").map { Member(it) },
                        executorId = null,
                        updatedAt = LocalDate(1, 1, 1)
                    ),
                ),
            ),
            onDelete = { _ -> },
            onTake = { _ -> },
            onNewTask = {},
            onInfoTransition = {},
            onBack = {},
        )
    }
}
