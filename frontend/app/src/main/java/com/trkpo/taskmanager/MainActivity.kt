package com.trkpo.taskmanager

import android.app.Application
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.trkpo.taskmanager.ui.pages.NotificationPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.trkpo.taskmanager.PrimaryAppDestinations.DONE
import com.trkpo.taskmanager.PrimaryAppDestinations.IN_PROGRESS
import com.trkpo.taskmanager.PrimaryAppDestinations.SERVERS
import com.trkpo.taskmanager.PrimaryAppDestinations.TEAMS
import com.trkpo.taskmanager.ui.pages.AdminLogin
import com.trkpo.taskmanager.ui.pages.CreateTask
import com.trkpo.taskmanager.ui.pages.CreateTeam
import com.trkpo.taskmanager.ui.pages.DoneTasks
import com.trkpo.taskmanager.ui.pages.InProgress
import com.trkpo.taskmanager.ui.pages.InitPage
import com.trkpo.taskmanager.ui.pages.LoginByLink
import com.trkpo.taskmanager.ui.pages.Servers
import com.trkpo.taskmanager.ui.pages.Tasks
import com.trkpo.taskmanager.ui.pages.TeamInfo
import com.trkpo.taskmanager.ui.pages.Teams
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme
import com.trkpo.taskmanager.ui.viewmodels.AdminLoginViewModel
import com.trkpo.taskmanager.ui.viewmodels.CreateTaskViewModel
import com.trkpo.taskmanager.ui.viewmodels.CreateTeamViewModel
import com.trkpo.taskmanager.ui.viewmodels.DoneTasksViewModel
import com.trkpo.taskmanager.ui.viewmodels.InProgressViewModel
import com.trkpo.taskmanager.ui.viewmodels.LoginByLinkViewModel
import com.trkpo.taskmanager.ui.viewmodels.ServersViewModel
import com.trkpo.taskmanager.ui.viewmodels.TasksViewModel
import com.trkpo.taskmanager.ui.viewmodels.TeamInfoViewModel
import com.trkpo.taskmanager.ui.viewmodels.TeamsViewModel
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.HiltAndroidApp


@HiltAndroidApp
class App : Application() // pleasing hilt

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var inbox: NotificationInbox
    private val openInbox = MutableStateFlow(false)
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) lifecycleScope.launch { inbox.refresh() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == NotificationInbox.OPEN_INBOX) openInbox.value = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openInbox.value = intent.action == NotificationInbox.OPEN_INBOX
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                inbox.profiles.collectLatest { profiles ->
                    if (profiles.isNotEmpty()) {
                        NotificationSyncJob.schedule(this@MainActivity)
                        val prefs = getPreferences(MODE_PRIVATE)
                        if (Build.VERSION.SDK_INT >= 33 &&
                            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                            !prefs.contains("asked_for_notifications")
                        ) {
                            prefs.edit().putBoolean("asked_for_notifications", true).apply()
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    inbox.refresh()
                    while (profiles.isNotEmpty()) {
                        delay(30_000)
                        inbox.refresh()
                    }
                }
            }
        }
        setContent {
            TaskManagerTheme {
                TaskManagerApp(inbox, openInbox)
            }
        }
    }
}

@Composable
fun TaskManagerApp(inbox: NotificationInbox, openInbox: MutableStateFlow<Boolean>) {
    val backStack = rememberNavBackStack(Init)
    androidx.compose.runtime.LaunchedEffect(openInbox) {
        openInbox.collect { requested ->
            if (requested) {
                if (backStack.lastOrNull() != Inbox) backStack.add(Inbox)
                openInbox.value = false
            }
        }
    }
    val currentPrimaryDestination by remember {
        derivedStateOf { fromDestination(backStack.last()) }
    }
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            PrimaryAppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            painterResource(it.icon),
                            contentDescription = stringResource(it.label)
                        )
                    },
                    label = { Text(stringResource(it.label)) },
                    selected = it == currentPrimaryDestination,
                    onClick = {
                        backStack.removeLastOrNull()
                        backStack.add(it.destination)
                    }
                )
            }
        }
    ) {
        val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }
        NavDisplay(
            backStack = backStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            onBack = onBack,
            entryProvider = entryProvider {
                entry<Inbox> { NotificationPage(inbox, onBack) }
                entry<Init> {
                    InitPage(
                        onAdminLoginClick = { backStack.add(AdminLogin) },
                        onLoginByLinkClick = { backStack.add(LoginByLink) }
                    )
                }
                entry<LoginByLink> {
                    val viewmodel = hiltViewModel<LoginByLinkViewModel>()
                    LoginByLink(
                        onSuccessfulLogin = {
                            backStack.add(Teams)
                        },
                        onBack = onBack,
                        viewmodel
                    )
                }
                entry<AdminLogin> {
                    val viewModel = hiltViewModel<AdminLoginViewModel>()
                    AdminLogin(
                        onSuccessfulLogin = {
                            backStack.add(Servers)
                        },
                        onBack = onBack,
                        viewModel
                    )
                }
                entry<Servers> {
                    val viewModel = hiltViewModel<ServersViewModel>()
                    Servers(
                        onLogin = {
                            backStack.add(Init)
                        },
                        onBack = onBack,
                        viewModel,
                    )
                }
                entry<Teams> {
                    val viewModel = hiltViewModel<TeamsViewModel>()
                    Teams(
                        onCreateNewTeam = { backStack.add(NewTeam) },
                        onTasksTransition = { backStack.add(Tasks(it)) },
                        onBack = onBack,
                        viewModel
                    )
                }
                entry<TeamInfo> {
                    val viewModel = hiltViewModel<TeamInfoViewModel>()
                    TeamInfo(
                        sessionId = it.sessionId,
                        onBack = onBack,
                        viewModel
                    )
                }
                entry<NewTeam> {
                    val viewModel = hiltViewModel<CreateTeamViewModel>()
                    CreateTeam(
                        onBack = onBack,
                        viewModel
                    )
                }
                entry<NewTask> {
                    val viewModel = hiltViewModel<CreateTaskViewModel>()
                    CreateTask(
                        sessionId = it.sessionId,
                        onBack = onBack,
                        viewModel
                    )
                }
                entry<Tasks> {
                    val viewModel = hiltViewModel<TasksViewModel>()
                    Tasks(
                        sessionId = it.sessionId,
                        onNewTask = { backStack.add(NewTask(it.sessionId)) },
                        onInfoTransition = { backStack.add(TeamInfo(it.sessionId)) },
                        onBack = onBack,
                        viewModel = viewModel,
                    )
                }
                entry<Done> {
                    val viewModel = hiltViewModel<DoneTasksViewModel>()
                    DoneTasks(
                        onBack = onBack,
                        viewModel = viewModel,
                    )
                }
                entry<InProgress> {
                    val viewModel = hiltViewModel<InProgressViewModel>()
                    InProgress(
                        onBack = onBack,
                        viewModel
                    )
                }
            }
        )
    }
}


enum class PrimaryAppDestinations(
    val label: Int,
    val icon: Int,
    val destination: NavKey,
) {
    NOTIFICATIONS(R.string.inbox, R.drawable.ic_inbox, Inbox),
    DONE(
        R.string.done_icon_label,
        R.drawable.ic_star,
        Done,
    ),
    IN_PROGRESS(
        R.string.in_progress_icon_label,
        R.drawable.ic_edit,
        InProgress
    ),
    TEAMS(
        R.string.teams_icon_label,
        R.drawable.ic_folder,
        Teams,
    ),
    SERVERS(
        R.string.servers_icon_label,
        R.drawable.ic_wifi,
        Servers
    );
}

fun fromDestination(key: NavKey?) = when (key) {
    Inbox -> PrimaryAppDestinations.NOTIFICATIONS
    is DoneCategory -> DONE
    is InProgressCategory -> IN_PROGRESS
    is TeamsCategory -> TEAMS
    is ServersCategory -> SERVERS
    else -> null
}
