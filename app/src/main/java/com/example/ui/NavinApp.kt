package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.firebase.AuthResult
import com.example.core.life.AppMode
import com.example.core.life.FinanceTxType
import com.example.core.life.LifeViewModel
import com.example.core.life.VoiceCaptureAction
import com.example.core.localization.appCopyFor
import com.example.core.localization.moduleCopyFor
import com.example.core.model.AgentId
import com.example.core.model.AppTab
import com.example.core.model.DashboardModuleId
import com.example.core.orchestrator.OrchestratorViewModel
import com.example.core.recall.RecallScheduler
import com.example.core.recall.RecallTab
import com.example.core.recall.RecallViewModel
import com.example.core.specialists.SpecialistsViewModel
import com.example.core.todo.TodoEnergyLevel
import com.example.core.todo.TodoHorizon
import com.example.core.todo.TodoPriority
import com.example.core.todo.TodoRepeatRule
import com.example.core.todo.TodoTimeSlot
import com.example.core.todo.TodoViewModel
import com.example.core.viewmodel.NavinViewModel
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.ThemePickerSheet
import com.example.ui.components.moduleIcon
import com.example.ui.life.VoiceCaptureDialog
import com.example.ui.life.lifeCopyFor
import com.example.ui.screens.AgentWorkspaceScreen
import com.example.ui.screens.AgentsHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DutyLogScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.LifeCalendarScreen
import com.example.ui.screens.LifeDashboardScreen
import com.example.ui.screens.ModuleDetailScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SmartRecallScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.screens.TodoScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VehicleScreen
import com.example.ui.screens.WellnessScreen
import com.example.ui.theme.NavinTheme
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_AI_HUB = "ai_hub"
private const val ROUTE_PRACTICE = "practice"
private const val ROUTE_SYLLABUS = "syllabus"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_MODULE = "module/{moduleKey}"
private const val ROUTE_AGENT = "agent/{agentKey}"
private const val ROUTE_RECALL = "recall"
private const val ROUTE_TODO = "todo"
private const val ROUTE_LIFE_HOME = "life_home"
private const val ROUTE_WELLNESS = "life_wellness"
private const val ROUTE_FINANCE = "life_finance"
private const val ROUTE_VEHICLE = "life_vehicle"
private const val ROUTE_DUTY = "life_duty"
private const val ROUTE_CALENDAR = "life_calendar"
private const val ROUTE_VAULT = "life_vault"

private data class NavTabSpec(
    val tab: AppTab,
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun NavinApp(viewModel: NavinViewModel) {
    val context = LocalContext.current
    val orchestratorViewModel: OrchestratorViewModel = viewModel(
        factory = OrchestratorViewModel.Factory(context)
    )
    val specialistsViewModel: SpecialistsViewModel = viewModel(
        factory = SpecialistsViewModel.Factory(context)
    )
    val recallViewModel: RecallViewModel = viewModel(
        factory = RecallViewModel.Factory(context)
    )
    val todoViewModel: TodoViewModel = viewModel(
        factory = TodoViewModel.Factory(context)
    )
    val lifeViewModel: LifeViewModel = viewModel(
        factory = LifeViewModel.Factory(context)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val orchState by orchestratorViewModel.uiState.collectAsStateWithLifecycle()
    val specState by specialistsViewModel.uiState.collectAsStateWithLifecycle()
    val recallState by recallViewModel.uiState.collectAsStateWithLifecycle()
    val todoState by todoViewModel.uiState.collectAsStateWithLifecycle()
    val lifeState by lifeViewModel.uiState.collectAsStateWithLifecycle()
    var showVoiceDialog by remember { mutableStateOf(false) }

    val copy = appCopyFor(state.language)
    val lifeCopy = lifeCopyFor(state.language)
    val navinColors = NavinTheme.colors
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    LaunchedEffect(orchState.user?.uid, state.examTrack) {
        specialistsViewModel.syncUser(orchState.user?.uid, state.examTrack, state.language)
    }

    LaunchedEffect(orchState.user?.uid) {
        recallViewModel.syncWithCloud(orchState.user?.uid)
        todoViewModel.syncWithCloud(orchState.user?.uid)
        lifeViewModel.syncWithCloud(orchState.user?.uid)
    }

    fun handleAuthResult(result: AuthResult) {
        when (result) {
            is AuthResult.Success -> orchestratorViewModel.onSignedIn(result.user)
            AuthResult.Cancelled -> orchestratorViewModel.onAuthError(null)
            is AuthResult.Error -> orchestratorViewModel.onAuthError(result.message)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun switchMode(nextMode: AppMode) {
        lifeViewModel.setAppMode(nextMode)
        val dest = if (nextMode == AppMode.LIFE) ROUTE_LIFE_HOME else ROUTE_HOME
        navigateToTab(dest)
    }

    // Mode-adaptive 5-tab mobile bottom navigation bar
    val studyTabs = listOf(
        NavTabSpec(AppTab.HOME, ROUTE_HOME, copy.navHome, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
        NavTabSpec(AppTab.AI_HUB, ROUTE_AI_HUB, copy.navAiHub, Icons.Rounded.Hub, Icons.Outlined.Hub),
        NavTabSpec(AppTab.PRACTICE, ROUTE_PRACTICE, copy.navPractice, Icons.Rounded.Quiz, Icons.Outlined.Quiz),
        NavTabSpec(AppTab.SYLLABUS, ROUTE_SYLLABUS, copy.navSyllabus, Icons.Rounded.Checklist, Icons.Outlined.Checklist),
        NavTabSpec(AppTab.PROFILE, ROUTE_PROFILE, copy.navProfile, Icons.Rounded.Person, Icons.Outlined.Person)
    )
    val lifeTabs = listOf(
        NavTabSpec(AppTab.HOME, ROUTE_LIFE_HOME, lifeCopy.navLifeHome, Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
        NavTabSpec(AppTab.AI_HUB, ROUTE_TODO, lifeCopy.navTasks, Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt),
        NavTabSpec(AppTab.PRACTICE, ROUTE_WELLNESS, lifeCopy.navWellness, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
        NavTabSpec(AppTab.SYLLABUS, ROUTE_FINANCE, lifeCopy.navFinance, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        NavTabSpec(AppTab.PROFILE, ROUTE_CALENDAR, lifeCopy.navMore, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth)
    )
    val tabs = if (lifeState.appMode == AppMode.LIFE) lifeTabs else studyTabs

    val showChrome = currentRoute in setOf(
        ROUTE_HOME, ROUTE_AI_HUB, ROUTE_PRACTICE, ROUTE_SYLLABUS, ROUTE_PROFILE,
        ROUTE_LIFE_HOME, ROUTE_WELLNESS, ROUTE_FINANCE, ROUTE_CALENDAR
    )

    fun openModule(id: DashboardModuleId) {
        when (id) {
            DashboardModuleId.PROFILE_SETTINGS -> navigateToTab(ROUTE_PROFILE)
            DashboardModuleId.SYLLABUS -> navigateToTab(ROUTE_SYLLABUS)
            DashboardModuleId.STUDY_PLANNER -> navController.navigate(ROUTE_RECALL)
            else -> navController.navigate("module/${id.routeKey}")
        }
    }

    fun openAgent(id: AgentId) {
        navController.navigate("agent/${id.routeKey}")
    }

    fun openDrawer() {
        scope.launch { drawerState.open() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showChrome,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = copy.drawerHeaderTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    Text(
                        text = copy.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = navinColors.cardBorder)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = copy.drawerToolsLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = navinColors.goldAccentStrong,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                    DashboardModuleId.entries.forEach { moduleId ->
                        val mc = moduleCopyFor(moduleId, state.language)
                        NavigationDrawerItem(
                            label = { Text(mc.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            icon = { Icon(moduleIcon(moduleId), contentDescription = null) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                openModule(moduleId)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            tabs.forEach { spec ->
                                val selected = currentRoute == spec.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(spec.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                            contentDescription = spec.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = spec.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = navinColors.onGoldContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        indicatorColor = navinColors.goldContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${spec.route}")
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
                    if (showChrome && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEach { spec ->
                                val selected = currentRoute == spec.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(spec.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                            contentDescription = spec.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = spec.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = navinColors.onGoldContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        indicatorColor = navinColors.goldContainer
                                    ),
                                    modifier = Modifier.testTag("rail_tab_${spec.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME
                        ) {
                            composable(ROUTE_HOME) {
                                val todayEpoch = RecallScheduler.todayEpochDay()
                                val dueCount = recallState.items.count { it.nextDueEpochDay <= todayEpoch }
                                val countdownBadge = RecallScheduler.formatCountdownBadge(recallState.config.examDateEpochDay, todayEpoch)
                                val todayTodos = todoState.items.filter {
                                    it.horizonEnum == TodoHorizon.DAILY && it.dueDateEpochDay == todayEpoch
                                }
                                val todoCompletedToday = todayTodos.count { it.isCompleted }
                                val todoTopThreeCount = todayTodos.count { it.isTopThree }
                                DashboardScreen(
                                    state = state,
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onCycleTheme = { viewModel.cycleQuickTheme() },
                                    onOpenNotifications = { viewModel.setNotificationSheetVisible(true) },
                                    onOpenMenu = ::openDrawer,
                                    onSelectExamTrack = viewModel::selectExamTrack,
                                    onSearchQueryChange = viewModel::updateModuleSearch,
                                    onOpenModule = ::openModule,
                                    onOpenAgent = ::openAgent,
                                    onOpenSettingsTab = { navigateToTab(ROUTE_PROFILE) },
                                    onOpenSmartRecall = { navController.navigate(ROUTE_RECALL) },
                                    recallDueCount = dueCount,
                                    recallStreakDays = recallState.streakDays,
                                    recallCountdownBadge = countdownBadge,
                                    onOpenTodo = { navController.navigate(ROUTE_TODO) },
                                    todoCompletedToday = todoCompletedToday,
                                    todoTotalToday = todayTodos.size,
                                    todoTopThreeCount = todoTopThreeCount,
                                    todoStreakDays = todoState.streakDays,
                                    currentMode = lifeState.appMode,
                                    onSwitchMode = ::switchMode
                                )
                            }
                            composable(ROUTE_LIFE_HOME) {
                                val todayEpoch = RecallScheduler.todayEpochDay()
                                val topThreeToday = todoState.items.filter {
                                    it.horizonEnum == TodoHorizon.DAILY && it.dueDateEpochDay == todayEpoch && it.isTopThree
                                }
                                val (curY, curM) = RecallScheduler.epochDayYearMonth(todayEpoch)
                                val monthTodos = todoState.items.filter {
                                    val (y, m) = RecallScheduler.epochDayYearMonth(it.dueDateEpochDay)
                                    y == curY && m == curM
                                }
                                val studyMinutesTotal = recallState.sessions
                                    .filter { !it.isBreak }
                                    .sumOf { it.durationSeconds / 60 }
                                LifeDashboardScreen(
                                    lifeState = lifeState,
                                    lifeViewModel = lifeViewModel,
                                    language = state.language,
                                    topThreeToday = topThreeToday,
                                    tasksCompletedMonth = monthTodos.count { it.isCompleted },
                                    tasksTotalMonth = monthTodos.size,
                                    studyMinutesTotal = studyMinutesTotal,
                                    onSwitchMode = ::switchMode,
                                    onOpenTodo = { navController.navigate(ROUTE_TODO) },
                                    onOpenWellness = { navController.navigate(ROUTE_WELLNESS) },
                                    onOpenFinance = { navController.navigate(ROUTE_FINANCE) },
                                    onOpenVehicle = { navController.navigate(ROUTE_VEHICLE) },
                                    onOpenDutyLog = { navController.navigate(ROUTE_DUTY) },
                                    onOpenCalendar = { navController.navigate(ROUTE_CALENDAR) },
                                    onOpenVault = { navController.navigate(ROUTE_VAULT) },
                                    onOpenFocus = {
                                        recallViewModel.selectTab(RecallTab.FOCUS)
                                        navController.navigate(ROUTE_RECALL)
                                    },
                                    onOpenVoiceCapture = { showVoiceDialog = true }
                                )
                            }
                            composable(ROUTE_WELLNESS) {
                                WellnessScreen(
                                    lifeState = lifeState,
                                    lifeViewModel = lifeViewModel,
                                    language = state.language,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) }
                                )
                            }
                            composable(ROUTE_FINANCE) {
                                FinanceScreen(
                                    lifeState = lifeState,
                                    lifeViewModel = lifeViewModel,
                                    language = state.language,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) }
                                )
                            }
                            composable(ROUTE_VEHICLE) {
                                VehicleScreen(
                                    lifeState = lifeState,
                                    lifeViewModel = lifeViewModel,
                                    language = state.language,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) }
                                )
                            }
                            composable(ROUTE_DUTY) {
                                DutyLogScreen(
                                    lifeState = lifeState,
                                    lifeViewModel = lifeViewModel,
                                    language = state.language,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) }
                                )
                            }
                            composable(ROUTE_CALENDAR) {
                                LifeCalendarScreen(
                                    lifeState = lifeState,
                                    lifeViewModel = lifeViewModel,
                                    recallItems = recallState.items,
                                    examDateEpochDay = recallState.config.examDateEpochDay,
                                    language = state.language,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) }
                                )
                            }
                            composable(ROUTE_VAULT) {
                                VaultScreen(
                                    lifeState = lifeState,
                                    lifeViewModel = lifeViewModel,
                                    language = state.language,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) }
                                )
                            }
                            composable(ROUTE_AI_HUB) {
                                AgentsHubScreen(
                                    state = state,
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onCycleTheme = { viewModel.cycleQuickTheme() },
                                    onOpenNotifications = { viewModel.setNotificationSheetVisible(true) },
                                    onOpenMenu = ::openDrawer,
                                    onSelectCategory = viewModel::selectAgentCategory,
                                    onOpenAgent = ::openAgent,
                                    onOpenSmartRecall = { navController.navigate(ROUTE_RECALL) }
                                )
                            }
                            composable(ROUTE_PRACTICE) {
                                PracticeHubScreen(
                                    state = state,
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onCycleTheme = { viewModel.cycleQuickTheme() },
                                    onOpenNotifications = { viewModel.setNotificationSheetVisible(true) },
                                    onOpenMenu = ::openDrawer,
                                    onOpenModule = ::openModule
                                )
                            }
                            composable(ROUTE_SYLLABUS) {
                                SyllabusScreen(
                                    state = state,
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onCycleTheme = { viewModel.cycleQuickTheme() },
                                    onOpenNotifications = { viewModel.setNotificationSheetVisible(true) },
                                    onOpenMenu = ::openDrawer,
                                    onToggleNanoTopic = viewModel::toggleNanoTopic,
                                    onAddTopicToRecall = { subject, topic ->
                                        recallViewModel.importSyllabusTopic(subject, topic)
                                    }
                                )
                            }
                            composable(ROUTE_PROFILE) {
                                ProfileSettingsScreen(
                                    state = state,
                                    orchState = orchState,
                                    onAuthResult = ::handleAuthResult,
                                    onSignOut = { orchestratorViewModel.signOut(context) },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onCycleTheme = { viewModel.cycleQuickTheme() },
                                    onOpenNotifications = { viewModel.setNotificationSheetVisible(true) },
                                    onOpenMenu = ::openDrawer,
                                    onSelectLanguage = viewModel::selectLanguage,
                                    onSelectThemeMode = viewModel::selectThemeMode,
                                    onSelectFontScale = viewModel::selectFontScale,
                                    onSelectExamTrack = viewModel::selectExamTrack,
                                    onSelectModel = viewModel::selectGeminiModel,
                                    onToggleOfflineCache = viewModel::setOfflineCacheEnabled,
                                    memoryRecords = specState.memoryRecords,
                                    onAddMemory = { type, value ->
                                        specialistsViewModel.addStudentMemory(type, value, state.examTrack, state.language)
                                    },
                                    onDeleteMemory = specialistsViewModel::deleteStudentMemory,
                                    recallConfig = recallState.config,
                                    onUpdateRecallConfig = recallViewModel::updateConfig
                                )
                            }
                            composable(ROUTE_RECALL) {
                                SmartRecallScreen(
                                    recallState = recallState,
                                    recallViewModel = recallViewModel,
                                    userId = orchState.user?.uid,
                                    examTrack = state.examTrack,
                                    language = state.language,
                                    preferredModelId = state.selectedModel.id,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onNavigateToSignIn = { promptMsg ->
                                        orchestratorViewModel.setSignInPrompt(promptMsg)
                                        navigateToTab(ROUTE_PROFILE)
                                    }
                                )
                            }
                            composable(ROUTE_TODO) {
                                val todayEpoch = RecallScheduler.todayEpochDay()
                                val countdownBadge = RecallScheduler.formatCountdownBadge(recallState.config.examDateEpochDay, todayEpoch)
                                TodoScreen(
                                    todoState = todoState,
                                    todoViewModel = todoViewModel,
                                    userId = orchState.user?.uid,
                                    examTrack = state.examTrack,
                                    language = state.language,
                                    preferredModelId = state.selectedModel.id,
                                    examCountdownBadge = countdownBadge,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onNavigateToSignIn = { promptMsg ->
                                        orchestratorViewModel.setSignInPrompt(promptMsg)
                                        navigateToTab(ROUTE_PROFILE)
                                    },
                                    onStartFocusForTask = { item ->
                                        recallViewModel.startFocusForTask(
                                            todoId = item.id,
                                            title = item.title,
                                            subject = item.subjectTag,
                                            category = item.category,
                                            estimatedMinutes = item.estimatedMinutes
                                        )
                                        navController.navigate(ROUTE_RECALL)
                                    },
                                    onAddToSmartRecall = { item ->
                                        recallViewModel.addTopic(
                                            subject = item.subjectTag,
                                            title = item.title,
                                            pagesCount = 0,
                                            estimatedMinutes = item.estimatedMinutes,
                                            notes = item.notes,
                                            sourceType = "notes"
                                        )
                                        todoViewModel.markLinkedRecall(item.id, "linked")
                                    }
                                )
                            }
                            composable(
                                route = ROUTE_MODULE,
                                arguments = listOf(navArgument("moduleKey") { type = NavType.StringType })
                            ) { entry ->
                                val moduleId = DashboardModuleId.fromRouteKey(entry.arguments?.getString("moduleKey"))
                                    ?: DashboardModuleId.STUDY_ASSISTANT
                                ModuleDetailScreen(
                                    moduleId = moduleId,
                                    state = state,
                                    orchState = orchState,
                                    specState = specState,
                                    specViewModel = specialistsViewModel,
                                    onAuthResult = ::handleAuthResult,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onOpenAgent = ::openAgent,
                                    onOpenModule = ::openModule,
                                    onAddNoteToRecall = { subject, title ->
                                        recallViewModel.addNoteToRecall(subject, title)
                                    }
                                )
                            }
                            composable(
                                route = ROUTE_AGENT,
                                arguments = listOf(navArgument("agentKey") { type = NavType.StringType })
                            ) { entry ->
                                val agentId = AgentId.fromRouteKey(entry.arguments?.getString("agentKey"))
                                    ?: AgentId.CHIEF_ORCHESTRATOR
                                AgentWorkspaceScreen(
                                    agentId = agentId,
                                    state = state,
                                    orchState = orchState,
                                    onAuthResult = ::handleAuthResult,
                                    onSignOut = { orchestratorViewModel.signOut(context) },
                                    onLanguagePrefChange = orchestratorViewModel::setLanguagePreference,
                                    onOrchDraftChange = orchestratorViewModel::updateDraft,
                                    onOrchSend = {
                                        orchestratorViewModel.sendQuery(
                                            examTrack = state.examTrack,
                                            appDefaultLanguage = state.language,
                                            preferredModelId = state.selectedModel.id
                                        )
                                    },
                                    onOrchNewSession = orchestratorViewModel::startNewSession,
                                    onOrchOpenHistory = { orchestratorViewModel.setHistorySheetVisible(true) },
                                    onOrchDismissHistory = { orchestratorViewModel.setHistorySheetVisible(false) },
                                    onOrchSelectSession = orchestratorViewModel::openSession,
                                    onOrchDeleteSession = orchestratorViewModel::deleteSession,
                                    onOrchVoiceStatus = orchestratorViewModel::setVoiceListening,
                                    onOrchVoiceTranscript = orchestratorViewModel::appendVoiceTranscript,
                                    onOrchClearError = orchestratorViewModel::clearError,
                                    onBack = { navController.popBackStack() },
                                    onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                    onOpenLinkedModule = ::openModule,
                                    onSelectAgent = ::openAgent,
                                    onPromptChange = { viewModel.updateAgentPrompt(agentId, it) },
                                    onModeChange = { viewModel.updateAgentMode(agentId, it) },
                                    onDifficultyChange = { viewModel.updateAgentDifficulty(agentId, it) },
                                    onCountChange = { viewModel.updateAgentCount(agentId, it) },
                                    onRunSpecialistAgent = { modeLabel, difficultyLabel, requestedCount ->
                                        val prompt = state.agentDrafts[agentId]?.prompt.orEmpty()
                                        orchestratorViewModel.runSpecialistAgent(
                                            agentId = agentId,
                                            prompt = prompt,
                                            examTrack = state.examTrack,
                                            modeLabel = modeLabel,
                                            difficultyLabel = difficultyLabel,
                                            requestedCount = requestedCount,
                                            appDefaultLanguage = state.language,
                                            preferredModelId = state.selectedModel.id,
                                            emptyPromptMessage = copy.enterPromptWarning,
                                            signInRequiredMessage = copy.backendPendingBody
                                        )
                                    },
                                    onClearSpecialistResult = {
                                        orchestratorViewModel.clearSpecialistResult(agentId)
                                    },
                                    onNavigateToSignIn = { promptMsg ->
                                        orchestratorViewModel.setSignInPrompt(promptMsg)
                                        navigateToTab(ROUTE_PROFILE)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showLanguageSheet) {
        LanguagePickerSheet(
            currentLanguage = state.language,
            copy = copy,
            onSelect = viewModel::selectLanguage,
            onDismiss = { viewModel.setLanguageSheetVisible(false) }
        )
    }

    if (state.showThemeSheet) {
        ThemePickerSheet(
            currentMode = state.themeMode,
            copy = copy,
            onSelect = viewModel::selectThemeMode,
            onDismiss = { viewModel.setThemeSheetVisible(false) }
        )
    }

    if (state.showNotificationSheet) {
        NotificationsSheet(
            copy = copy,
            onDismiss = { viewModel.setNotificationSheetVisible(false) }
        )
    }

    if (showVoiceDialog) {
        VoiceCaptureDialog(
            copy = lifeCopy,
            onDismiss = { showVoiceDialog = false },
            onConfirmAction = { action ->
                val today = RecallScheduler.todayEpochDay()
                when (action) {
                    is VoiceCaptureAction.AddExpense -> {
                        lifeViewModel.addFinanceTx(
                            txType = FinanceTxType.EXPENSE,
                            amount = action.amount,
                            category = action.category,
                            paymentMode = "UPI",
                            dateEpochDay = today,
                            note = action.note
                        )
                    }
                    is VoiceCaptureAction.AddTodo -> {
                        todoViewModel.saveTodo(
                            existingId = null,
                            title = action.title,
                            notes = "Captured via Voice",
                            horizon = TodoHorizon.DAILY,
                            timeSlot = TodoTimeSlot.ANYTIME,
                            scheduledTime = action.scheduledTime,
                            priority = TodoPriority.MEDIUM,
                            energyLevel = TodoEnergyLevel.HIGH_FOCUS,
                            subjectTag = "General Studies",
                            category = action.category,
                            estimatedMinutes = 30,
                            dueDateEpochDay = action.dueEpochDay,
                            reminderTime = action.scheduledTime,
                            repeatRule = TodoRepeatRule.NONE,
                            subTasks = emptyList(),
                            isTopThree = false
                        )
                    }
                    is VoiceCaptureAction.AddLedger -> {
                        lifeViewModel.addLedgerEntry(
                            personName = action.personName,
                            amount = action.amount,
                            direction = action.direction,
                            note = action.note,
                            dateEpochDay = today
                        )
                    }
                    is VoiceCaptureAction.AddHabitWater -> {
                        lifeViewModel.addWaterGlass(today, action.glasses)
                    }
                    is VoiceCaptureAction.Unknown -> Unit
                }
                showVoiceDialog = false
            }
        )
    }
}
