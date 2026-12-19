package com.example.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.QueuePlayNext
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.XecutionAiService
import com.example.data.XecutionRepository
import com.example.firebase.signOutUser
import com.example.model.AccentTheme
import com.example.model.ApprovalStatus
import com.example.model.UiState
import com.example.model.UserProfile
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionBrandLockup
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.ApprovalsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.CommandScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkflowsScreen
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceLayer1
import com.example.ui.theme.TitaniumGray
import com.example.ui.theme.XecutionTheme
import com.example.viewmodel.XecutionViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class PrimaryTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    COMMAND("command", "Command", Icons.Rounded.Terminal, Icons.Outlined.Terminal),
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    QUEUE("queue", "Queue", Icons.Rounded.QueuePlayNext, Icons.Outlined.QueuePlayNext),
    AGENTS("agents", "Agents", Icons.Rounded.SmartToy, Icons.Outlined.SmartToy),
    APPROVALS("approvals", "Approvals", Icons.Rounded.Shield, Icons.Outlined.Shield)
}

private enum class SubScreen(val title: String) {
    WORKFLOWS("Workflows"),
    FILES("Files & Data"),
    NOTIFICATIONS("Alerts & Audit"),
    SETTINGS("Settings"),
    BLUEPRINT("Project Blueprint")
}

@Composable
fun XecutionRoot() {
    val context = LocalContext.current
    val firebaseAuth = remember(context) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        } catch (e: Exception) {
            Log.e("XecutionRoot", "FirebaseAuth unavailable during startup", e)
            null
        }
    }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        XecutionTheme(accentTheme = AccentTheme.CYAN) {
            AuthScreen(onAuthSuccess = { currentUser = firebaseAuth?.currentUser })
        }
    } else {
        key(user.uid) {
            val vm: XecutionViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        XecutionViewModel(
                            repository = XecutionRepository(db),
                            aiService = XecutionAiService(),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName ?: "Operator",
                            initialEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            XecutionShell(viewModel = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XecutionShell(viewModel: XecutionViewModel) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val agentsState by viewModel.agentsState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val workflowsState by viewModel.workflowsState.collectAsStateWithLifecycle()
    val approvalsState by viewModel.approvalsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val filesState by viewModel.filesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()

    val isAiBusy by viewModel.isAiBusy.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val commandMode by viewModel.commandMode.collectAsStateWithLifecycle()
    val selectedAgentId by viewModel.selectedAgentId.collectAsStateWithLifecycle()
    val pendingPlan by viewModel.pendingPlan.collectAsStateWithLifecycle()
    val opsBriefing by viewModel.opsBriefing.collectAsStateWithLifecycle()
    val isBriefingLoading by viewModel.isBriefingLoading.collectAsStateWithLifecycle()
    val selectedTaskId by viewModel.selectedTaskIdForDetail.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(userId = viewModel.currentUserId)
    val agents = (agentsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val workflows = (workflowsState as? UiState.Success)?.data.orEmpty()
    val approvals = (approvalsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val files = (filesState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()

    val pendingApprovalsCount = remember(approvals) {
        approvals.count { ApprovalStatus.safeParse(it.status) == ApprovalStatus.PENDING }
    }
    val unreadNotifCount = remember(notifications) {
        notifications.count { !it.readFlag }
    }

    var currentTab by remember { mutableStateOf(PrimaryTab.COMMAND) }
    var activeSubScreen by remember { mutableStateOf<SubScreen?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val accentTheme = AccentTheme.safeParse(profile.darkAccent)

    XecutionTheme(accentTheme = accentTheme) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SurfaceLayer1,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                        navigationIcon = {
                            if (activeSubScreen != null) {
                                IconButton(
                                    onClick = { activeSubScreen = null },
                                    modifier = Modifier.testTag("back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                }
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activeSubScreen == null) {
                                    XecutionBrandLockup(
                                        markSize = 20.dp,
                                        showTagline = false,
                                        showDivider = false,
                                        accentColor = MaterialTheme.colorScheme.primary
                                    )
                                    StatusPill(
                                        label = if (profile.emergencyStop) "STOPPED" else "LIVE",
                                        color = if (profile.emergencyStop) NeonCrimson else NeonEmerald,
                                        showDot = true
                                    )
                                } else {
                                    Text(
                                        text = activeSubScreen?.title.orEmpty(),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { activeSubScreen = SubScreen.BLUEPRINT },
                                modifier = Modifier.testTag("open_blueprint_button")
                            ) {
                                Icon(Icons.Rounded.Architecture, contentDescription = "Project Blueprint")
                            }
                            IconButton(
                                onClick = { activeSubScreen = SubScreen.NOTIFICATIONS },
                                modifier = Modifier.testTag("open_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifCount > 0) {
                                            Badge { Text("$unreadNotifCount") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                                }
                            }
                            IconButton(
                                onClick = { activeSubScreen = SubScreen.SETTINGS },
                                modifier = Modifier.testTag("open_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail && activeSubScreen == null) {
                        NavigationBar(
                            containerColor = SurfaceLayer1,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            PrimaryTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = PureWhite,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                        unselectedIconColor = TitaniumGray,
                                        unselectedTextColor = TitaniumGray
                                    ),
                                    icon = {
                                        if (tab == PrimaryTab.APPROVALS && pendingApprovalsCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$pendingApprovalsCount") } }) {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && activeSubScreen == null) {
                        NavigationRail(
                            containerColor = SurfaceLayer1,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.size(8.dp))
                            PrimaryTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        if (tab == PrimaryTab.APPROVALS && pendingApprovalsCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$pendingApprovalsCount") } }) {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                        Spacer(Modifier.width(1.dp))
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (activeSubScreen) {
                            SubScreen.WORKFLOWS -> WorkflowsScreen(
                                workflows = workflows,
                                onBack = { activeSubScreen = null },
                                onSaveWorkflow = viewModel::saveWorkflow,
                                onToggleStatus = viewModel::toggleWorkflowStatus,
                                onRunWorkflow = { wf ->
                                    viewModel.runWorkflow(wf)
                                    activeSubScreen = null
                                    currentTab = PrimaryTab.QUEUE
                                },
                                onDeleteWorkflow = viewModel::deleteWorkflow
                            )
                            SubScreen.FILES -> FilesScreen(
                                files = files,
                                onBack = { activeSubScreen = null },
                                onImportFile = viewModel::addImportedFile,
                                onDeleteFile = viewModel::deleteFile
                            )
                            SubScreen.NOTIFICATIONS -> NotificationsScreen(
                                notifications = notifications,
                                auditLogs = auditLogs,
                                onBack = { activeSubScreen = null },
                                onMarkRead = viewModel::markNotificationRead,
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onDeleteNotification = viewModel::deleteNotification
                            )
                            SubScreen.SETTINGS -> SettingsScreen(
                                profile = profile,
                                onBack = { activeSubScreen = null },
                                onUpdateSettings = viewModel::updateSettings,
                                onToggleEmergencyStop = viewModel::toggleEmergencyStop,
                                onOpenBlueprint = { activeSubScreen = SubScreen.BLUEPRINT },
                                onSignOut = {
                                    signOutUser(CredentialManager.create(context), scope)
                                }
                            )
                            SubScreen.BLUEPRINT -> BlueprintScreen(onBack = { activeSubScreen = null })
                            null -> when (currentTab) {
                                PrimaryTab.COMMAND -> CommandScreen(
                                    messages = messages,
                                    agents = agents,
                                    profile = profile,
                                    commandMode = commandMode,
                                    selectedAgentId = selectedAgentId,
                                    pendingPlan = pendingPlan,
                                    isAiBusy = isAiBusy,
                                    streamingReply = streamingReply,
                                    aiError = aiError,
                                    onModeChange = viewModel::setCommandMode,
                                    onSelectAgent = viewModel::selectTargetAgent,
                                    onSendCommand = viewModel::submitCommand,
                                    onUpdatePendingPlan = viewModel::updatePendingPlan,
                                    onExecutePendingPlan = viewModel::confirmAndExecutePendingPlan,
                                    onSavePendingPlanAsWorkflow = viewModel::savePendingPlanAsWorkflow,
                                    onDismissPendingPlan = viewModel::dismissPendingPlan,
                                    onClearChat = viewModel::clearChat,
                                    onDismissError = viewModel::dismissAiError,
                                    onOpenTask = { taskId ->
                                        viewModel.openTaskDetail(taskId)
                                        currentTab = PrimaryTab.QUEUE
                                    },
                                    onToggleEmergencyStop = viewModel::toggleEmergencyStop
                                )
                                PrimaryTab.DASHBOARD -> DashboardScreen(
                                    profile = profile,
                                    agents = agents,
                                    tasks = tasks,
                                    workflows = workflows,
                                    approvals = approvals,
                                    auditLogs = auditLogs,
                                    opsBriefing = opsBriefing,
                                    isBriefingLoading = isBriefingLoading,
                                    onGenerateBriefing = viewModel::generateOpsBriefing,
                                    onRunRecommendedCommand = { cmd ->
                                        currentTab = PrimaryTab.COMMAND
                                        viewModel.submitCommand(cmd)
                                    },
                                    onToggleEmergencyStop = viewModel::toggleEmergencyStop,
                                    onNavigateAgents = { currentTab = PrimaryTab.AGENTS },
                                    onNavigateQueue = { currentTab = PrimaryTab.QUEUE },
                                    onNavigateApprovals = { currentTab = PrimaryTab.APPROVALS },
                                    onNavigateWorkflows = { activeSubScreen = SubScreen.WORKFLOWS },
                                    onNavigateFiles = { activeSubScreen = SubScreen.FILES },
                                    onNavigateBlueprint = { activeSubScreen = SubScreen.BLUEPRINT }
                                )
                                PrimaryTab.QUEUE -> QueueScreen(
                                    tasks = tasks,
                                    selectedTaskIdForDetail = selectedTaskId,
                                    onSelectTaskForDetail = viewModel::openTaskDetail,
                                    onPauseTask = viewModel::pauseTask,
                                    onResumeOrRetryTask = viewModel::resumeOrRetryTask,
                                    onCancelTask = viewModel::cancelTask,
                                    onSaveAsWorkflow = viewModel::saveTaskAsWorkflow,
                                    onDeleteTask = viewModel::deleteTask
                                )
                                PrimaryTab.AGENTS -> AgentsScreen(
                                    agents = agents,
                                    onSaveAgent = viewModel::saveAgent,
                                    onToggleStatus = viewModel::toggleAgentStatus,
                                    onDeleteAgent = viewModel::deleteAgent
                                )
                                PrimaryTab.APPROVALS -> ApprovalsScreen(
                                    approvals = approvals,
                                    onApprove = viewModel::approveAction,
                                    onReject = viewModel::rejectAction,
                                    onApproveAllLowRisk = viewModel::approveAllLowRisk
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
