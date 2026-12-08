package com.trkpo.taskmanager.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trkpo.taskmanager.NotificationInbox
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.label
import com.trkpo.taskmanager.ui.components.TaskManagerAppBar
import kotlinx.coroutines.launch

@Composable
fun NotificationPage(inbox: NotificationInbox, onBack: () -> Unit) {
    val entries by inbox.items.collectAsStateWithLifecycle()
    val failed by inbox.failed.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    Scaffold(topBar = { TaskManagerAppBar(stringResource(R.string.inbox), onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (failed) item {
                Text(stringResource(R.string.inbox_failed))
                TextButton(onClick = { scope.launch { inbox.refresh() } }) {
                    Text(stringResource(R.string.retry_action))
                }
            }
            if (!failed && entries.isEmpty()) item { Text(stringResource(R.string.inbox_empty)) }
            items(entries, key = { it.key }) { item ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(item.event.label()), style = MaterialTheme.typography.titleMedium)
                        Text(item.event.taskTitle)
                        Text(stringResource(R.string.inbox_profile, item.profile.name, item.profile.role))
                        if (!item.event.isRead) {
                            TextButton(onClick = { scope.launch { inbox.read(item) } }) {
                                Text(stringResource(R.string.inbox_read))
                            }
                        }
                    }
                }
            }
        }
    }
}
