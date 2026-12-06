package com.trkpo.taskmanager.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import com.trkpo.taskmanager.ui.viewmodels.InProgressViewModel
import kotlinx.datetime.LocalDate

@Composable
fun InProgress(
    onBack: () -> Unit,
    viewModel: InProgressViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(null)
    InProgressRender(
        uiState = uiState,
        onReject = { viewModel.reject(it) },
        onDone = { viewModel.markAsDone(it) },
        onBack = onBack
    )
}

@Composable
fun InProgressRender(
    uiState: List<Task>?,
    onReject: (String) -> Unit,
    onDone: (String) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TaskManagerAppBar(
                stringResource(R.string.in_progress),
                onBack,
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        if (uiState == null) {
            CircularProgressIndicator(Modifier.padding(innerPadding))
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(innerPadding + PaddingValues(32.dp))
            ) {
                items(items = uiState, key = { it.id }) {
                    TaskCard(
                        name = it.title,
                        description = it.description,
                        isActive = true,
                        delete = {},
                        actions = {
                            Row {
                                TaskCardDefaults.RejectButton { onReject(it.id) }
                                Spacer(Modifier.weight(1f))
                                TaskCardDefaults.DoneButton { onDone(it.id) }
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
fun PreviewInProgress() {
    TaskManagerTheme {
        InProgressRender(
            uiState = listOf(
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
            onReject = {},
            onDone = {},
            onBack = {},
        )
    }
}
