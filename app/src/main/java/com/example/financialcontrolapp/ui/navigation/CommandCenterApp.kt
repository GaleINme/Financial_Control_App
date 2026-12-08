package com.example.financialcontrolapp.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.ui.comms.CommsScreen
import com.example.financialcontrolapp.ui.comms.CommsViewModel
import com.example.financialcontrolapp.ui.dashboard.DashboardScreen
import com.example.financialcontrolapp.ui.dashboard.DashboardViewModel
import com.example.financialcontrolapp.ui.finance.FinanceScreen
import com.example.financialcontrolapp.ui.finance.FinanceViewModel
import com.example.financialcontrolapp.ui.food.FoodScreen
import com.example.financialcontrolapp.ui.food.FoodViewModel
import com.example.financialcontrolapp.ui.health.HealthScreen
import com.example.financialcontrolapp.ui.health.HealthViewModel
import com.example.financialcontrolapp.ui.settings.SettingsScreen
import com.example.financialcontrolapp.ui.settings.SettingsViewModel
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.ObsidianBackground
import com.example.financialcontrolapp.ui.theme.ObsidianSurface
import com.example.financialcontrolapp.ui.theme.ObsidianSurfaceVariant
import com.example.financialcontrolapp.ui.theme.TextMuted
import com.example.financialcontrolapp.ui.theme.TextPrimary
import com.example.financialcontrolapp.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandCenterApp(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BottomNavDestination.DASHBOARD.route

    val dashboardVm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
    val financeVm: FinanceViewModel = viewModel(factory = FinanceViewModel.factory(container))
    val foodVm: FoodViewModel = viewModel(factory = FoodViewModel.factory(container))
    val healthVm: HealthViewModel = viewModel(factory = HealthViewModel.factory(container))
    val commsVm: CommsViewModel = viewModel(factory = CommsViewModel.factory(container))
    val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))

    val dashboardState by dashboardVm.uiState.collectAsStateWithLifecycle()

    val isSettings = currentRoute == SETTINGS_ROUTE
    val currentTitle = when (currentRoute) {
        BottomNavDestination.DASHBOARD.route -> "Pulse Command"
        BottomNavDestination.FINANCE.route -> "Financial Monitor"
        BottomNavDestination.FOOD.route -> "Food & Calories"
        BottomNavDestination.HEALTH.route -> "Health Monitor"
        BottomNavDestination.COMMS.route -> "Comms Hub"
        SETTINGS_ROUTE -> "Settings & Privacy"
        else -> "Pulse Command"
    }

    fun navigateTopLevel(dest: BottomNavDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ObsidianBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianSurface,
                    titleContentColor = TextPrimary,
                    actionIconContentColor = TextPrimary,
                    navigationIconContentColor = TextPrimary,
                ),
                navigationIcon = {
                    if (isSettings) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                    }
                },
                actions = {
                    if (!isSettings) {
                        IconButton(onClick = { navController.navigate(SETTINGS_ROUTE) }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isSettings) {
                NavigationBar(
                    containerColor = ObsidianSurface,
                    tonalElevation = 0.dp,
                ) {
                    BottomNavDestination.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest) },
                            icon = {
                                if (dest == BottomNavDestination.COMMS && dashboardState.unreadMessagesCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = VioletAccent) {
                                                Text(
                                                    text = dashboardState.unreadMessagesCount.coerceAtMost(99).toString(),
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                } else {
                                    Icon(dest.icon, contentDescription = dest.label)
                                }
                            },
                            label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldAccent,
                                selectedTextColor = EmeraldAccent,
                                indicatorColor = ObsidianSurfaceVariant,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = BottomNavDestination.DASHBOARD.route,
            ) {
                composable(BottomNavDestination.DASHBOARD.route) {
                    DashboardScreen(
                        viewModel = dashboardVm,
                        onNavigateToModule = { navigateTopLevel(it) },
                    )
                }
                composable(BottomNavDestination.FINANCE.route) {
                    FinanceScreen(viewModel = financeVm)
                }
                composable(BottomNavDestination.FOOD.route) {
                    FoodScreen(viewModel = foodVm)
                }
                composable(BottomNavDestination.HEALTH.route) {
                    HealthScreen(viewModel = healthVm)
                }
                composable(BottomNavDestination.COMMS.route) {
                    CommsScreen(viewModel = commsVm)
                }
                composable(SETTINGS_ROUTE) {
                    SettingsScreen(viewModel = settingsVm)
                }
            }
        }
    }
}
