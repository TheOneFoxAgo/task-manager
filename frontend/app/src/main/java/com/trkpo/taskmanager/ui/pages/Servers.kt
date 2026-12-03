package com.trkpo.taskmanager.ui.pages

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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.data.database.dao.ServerWithIsAdmin
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme
import com.trkpo.taskmanager.ui.viewmodels.ServersViewModel

@Composable
fun Servers(
    onLogin: (Long?) -> Unit,
    onBack: () -> Unit,
    viewModel: ServersViewModel
) {
    val uiState by viewModel.list().collectAsStateWithLifecycle(listOf())
    ServersRender(
        uiState,
        onLogin = onLogin,
        onLogout = viewModel::logout,
        onBack = onBack,
    )
}

@Composable
fun ServersRender(
    uiState: List<ServerWithIsAdmin>,
    onLogin: (Long?) -> Unit,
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
                        stringResource(R.string.servers),
                        textAlign = TextAlign.Center
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onLogin(null) }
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
                    Text(stringResource(R.string.login_to_server))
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
                key = { idx -> uiState[idx].id }
            ) { idx ->
                val server = uiState[idx]
                ServerCard(
                    link = server.link,
                    isAdmin = server.isAdmin,
                    onLogin = { onLogin(server.id) },
                    onLogout = { onLogout(server.id) },
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ServerCard(
    link: String,
    isAdmin: Boolean,
    onLogin: () -> Unit,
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
            if (isAdmin) {
                FilledIconButton(
                    onClick = onLogout,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_cancel),
                        contentDescription = stringResource(R.string.admin_logout_description),
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize)
                    )
                }
            } else {
                Spacer(Modifier.size(56.dp))
            }
            Text(link, Modifier.weight(1f))
            if (!isAdmin) {
                IconButton(onClick = onLogin) {
                    Icon(
                        painterResource(R.drawable.ic_forward),
                        contentDescription = stringResource(R.string.goto_teams_description),
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewServers() {
    TaskManagerTheme {
        ServersRender(
            listOf(
                ServerWithIsAdmin(0, "https://example.com", true),
                ServerWithIsAdmin(1, "https://placeholder.com", false),
                ServerWithIsAdmin(2, "https://anotherone.com", false),
            ),
            onLogin = {},
            onLogout = {},
            onBack = {}
        )
    }
}
