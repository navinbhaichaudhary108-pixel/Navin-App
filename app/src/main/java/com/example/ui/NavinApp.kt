package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.localization.appCopyFor
import com.example.core.model.AgentId
import com.example.core.model.AppTab
import com.example.core.model.DashboardModuleId
import com.example.core.viewmodel.NavinViewModel
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.ThemePickerSheet
import com.example.ui.screens.AgentWorkspaceScreen
import com.example.ui.screens.AgentsHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ModuleDetailScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StudyHubScreen
import com.example.ui.theme.NavinTheme

private const val ROUTE_HOME = "home"
private const val ROUTE_AGENTS = "agents"
private const val ROUTE_STUDY_HUB = "study_hub"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_MODULE = "module/{moduleKey}"
private const val ROUTE_AGENT = "agent/{agentKey}"

private data class NavTabSpec(
    val tab: AppTab,
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun NavinApp(viewModel: NavinViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val copy = appCopyFor(state.language)
    val navinColors = NavinTheme.colors
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val tabs = listOf(
        NavTabSpec(AppTab.HOME, ROUTE_HOME, copy.navHome, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
        NavTabSpec(AppTab.AGENTS, ROUTE_AGENTS, copy.navAgents, Icons.Rounded.Hub, Icons.Outlined.Hub),
        NavTabSpec(AppTab.STUDY_HUB, ROUTE_STUDY_HUB, copy.navStudyHub, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
        NavTabSpec(AppTab.PROFILE, ROUTE_PROFILE, copy.navProfile, Icons.Rounded.Settings, Icons.Outlined.Settings)
    )

    val showChrome = currentRoute in setOf(ROUTE_HOME, ROUTE_AGENTS, ROUTE_STUDY_HUB, ROUTE_PROFILE)

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openModule(id: DashboardModuleId) {
        if (id == DashboardModuleId.PROFILE_SETTINGS) {
            navigateToTab(ROUTE_PROFILE)
        } else {
            navController.navigate("module/${id.routeKey}")
        }
    }

    fun openAgent(id: AgentId) {
        navController.navigate("agent/${id.routeKey}")
    }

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
                            DashboardScreen(
                                state = state,
                                onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                onCycleTheme = { viewModel.cycleQuickTheme() },
                                onSelectExamTrack = viewModel::selectExamTrack,
                                onSearchQueryChange = viewModel::updateModuleSearch,
                                onOpenModule = ::openModule,
                                onOpenAgent = ::openAgent,
                                onOpenSettingsTab = { navigateToTab(ROUTE_PROFILE) }
                            )
                        }
                        composable(ROUTE_AGENTS) {
                            AgentsHubScreen(
                                state = state,
                                onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                onCycleTheme = { viewModel.cycleQuickTheme() },
                                onSelectCategory = viewModel::selectAgentCategory,
                                onOpenAgent = ::openAgent
                            )
                        }
                        composable(ROUTE_STUDY_HUB) {
                            StudyHubScreen(
                                state = state,
                                onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                onCycleTheme = { viewModel.cycleQuickTheme() },
                                onOpenModule = ::openModule
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            ProfileSettingsScreen(
                                state = state,
                                onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                onCycleTheme = { viewModel.cycleQuickTheme() },
                                onSelectLanguage = viewModel::selectLanguage,
                                onSelectThemeMode = viewModel::selectThemeMode,
                                onSelectFontScale = viewModel::selectFontScale,
                                onSelectExamTrack = viewModel::selectExamTrack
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
                                onBack = { navController.popBackStack() },
                                onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                onOpenAgent = ::openAgent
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
                                onBack = { navController.popBackStack() },
                                onOpenLanguageSheet = { viewModel.setLanguageSheetVisible(true) },
                                onOpenLinkedModule = ::openModule,
                                onSelectAgent = ::openAgent,
                                onPromptChange = { viewModel.updateAgentPrompt(agentId, it) },
                                onModeChange = { viewModel.updateAgentMode(agentId, it) },
                                onDifficultyChange = { viewModel.updateAgentDifficulty(agentId, it) },
                                onCountChange = { viewModel.updateAgentCount(agentId, it) },
                                onValidateDraft = { viewModel.validateAgentDraft(agentId) }
                            )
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
}
