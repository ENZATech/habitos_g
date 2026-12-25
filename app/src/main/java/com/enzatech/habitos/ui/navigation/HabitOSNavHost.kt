package com.enzatech.habitos.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.enzatech.habitos.R
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.focus.FocusRoute
import com.enzatech.habitos.ui.inbox.InboxRoute
import com.enzatech.habitos.ui.plan.PlanRoute
import com.enzatech.habitos.ui.recovery.WeeklyResetScreen
import com.enzatech.habitos.ui.recovery.WeeklyResetViewModel
import com.enzatech.habitos.ui.rewards.RewardsRoute
import com.enzatech.habitos.ui.routines.RoutineRunRoute
import com.enzatech.habitos.ui.routines.RoutinesRoute
import com.enzatech.habitos.ui.settings.SettingsRoute
import com.enzatech.habitos.ui.theme.HabitOSTheme
import com.enzatech.habitos.ui.today.TodayRoute

const val FOCUS_ROUTE_PATTERN = "focus/{taskId}"
const val ROUTINE_RUN_ROUTE_PATTERN = "routine_run/{routineId}"
const val WEEKLY_RESET_ROUTE = "weekly_reset"
const val SETTINGS_ROUTE = "settings"

@Composable
fun HabitOSAppScaffold(
    container: AppContainer? = null,
    initialFocusTaskId: Long? = null,
    openWeeklyReset: Boolean = false,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute?.startsWith("focus/") != true &&
        currentRoute?.startsWith("routine_run/") != true &&
        currentRoute != WEEKLY_RESET_ROUTE &&
        currentRoute != SETTINGS_ROUTE

    LaunchedEffect(initialFocusTaskId) {
        if (initialFocusTaskId != null && initialFocusTaskId > 0L) {
            navController.navigate("focus/$initialFocusTaskId")
        }
    }

    LaunchedEffect(openWeeklyReset) {
        if (openWeeklyReset) {
            navController.navigate(WEEKLY_RESET_ROUTE)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                HabitOSBottomBar(navController = navController)
            }
        },
    ) { innerPadding ->
        HabitOSNavHost(
            navController = navController,
            container = container,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
fun HabitOSNavHost(
    navController: NavHostController,
    container: AppContainer? = null,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = HabitOSDestination.TODAY.route,
        modifier = modifier.fillMaxSize(),
    ) {
        composable(route = HabitOSDestination.TODAY.route) {
            if (container != null) {
                TodayRoute(
                    container = container,
                    onOpenInbox = {
                        navController.navigate(HabitOSDestination.INBOX.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onStartFocus = { taskId -> navController.navigate("focus/$taskId") },
                    onRunRoutine = { routineId -> navController.navigate("routine_run/$routineId") },
                    onOpenWeeklyReset = { navController.navigate(WEEKLY_RESET_ROUTE) },
                )
            } else {
                TabPlaceholderScreen(title = stringResource(id = R.string.nav_today))
            }
        }
        composable(route = HabitOSDestination.INBOX.route) {
            if (container != null) {
                InboxRoute(container = container)
            } else {
                TabPlaceholderScreen(title = stringResource(id = R.string.nav_inbox))
            }
        }
        composable(route = HabitOSDestination.PLAN.route) {
            if (container != null) {
                PlanRoute(container = container)
            } else {
                TabPlaceholderScreen(title = stringResource(id = R.string.nav_plan))
            }
        }
        composable(route = HabitOSDestination.ROUTINES.route) {
            if (container != null) {
                RoutinesRoute(
                    container = container,
                    onRunRoutine = { routineId -> navController.navigate("routine_run/$routineId") },
                )
            } else {
                TabPlaceholderScreen(title = stringResource(id = R.string.nav_routines))
            }
        }
        composable(route = HabitOSDestination.ME.route) {
            if (container != null) {
                RewardsRoute(
                    container = container,
                    onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                )
            } else {
                TabPlaceholderScreen(title = stringResource(id = R.string.nav_me))
            }
        }
        composable(
            route = FOCUS_ROUTE_PATTERN,
            arguments = listOf(navArgument("taskId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getLong("taskId") ?: 0L
            if (container != null) {
                FocusRoute(
                    taskId = taskId,
                    container = container,
                    onExit = { navController.popBackStack() },
                )
            }
        }
        composable(
            route = ROUTINE_RUN_ROUTE_PATTERN,
            arguments = listOf(navArgument("routineId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val routineId = backStackEntry.arguments?.getLong("routineId") ?: 0L
            if (container != null) {
                RoutineRunRoute(
                    routineId = routineId,
                    container = container,
                    onExit = { navController.popBackStack() },
                )
            }
        }
        composable(route = WEEKLY_RESET_ROUTE) {
            if (container != null) {
                val vm: WeeklyResetViewModel = viewModel(
                    factory = WeeklyResetViewModel.factory(container.taskRepository),
                )
                WeeklyResetScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
        composable(route = SETTINGS_ROUTE) {
            if (container != null) {
                SettingsRoute(
                    container = container,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun HabitOSBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Column {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            HabitOSDestination.entries.forEach { destination ->
                val selected = currentDestination?.hierarchy?.any {
                    it.route == destination.route
                } == true
                val label = stringResource(id = destination.labelRes)

                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = label,
                        )
                    },
                    label = {
                        Text(text = label, style = MaterialTheme.typography.labelMedium)
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
private fun TabPlaceholderScreen(title: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.placeholder_coming_soon),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HabitOSAppScaffoldPreview() {
    HabitOSTheme {
        HabitOSAppScaffold()
    }
}