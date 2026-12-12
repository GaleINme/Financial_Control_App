package com.example.financialcontrolapp.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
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
import com.example.financialcontrolapp.ui.components.ThemeModeToggleButton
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
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.ThemeViewModel
import com.example.financialcontrolapp.ui.theme.tabular
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandCenterApp(
    container: AppContainer,
    themeViewModel: ThemeViewModel,
    isConnectingGoogle: Boolean = false,
    googleConnectError: String? = null,
    onConnectGoogleClick: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BottomNavDestination.DASHBOARD.route
    val haptic = LocalHapticFeedback.current
    val colors = AppTheme.colors

    val dashboardVm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
    val financeVm: FinanceViewModel = viewModel(factory = FinanceViewModel.factory(container))
    val foodVm: FoodViewModel = viewModel(factory = FoodViewModel.factory(container))
    val healthVm: HealthViewModel = viewModel(factory = HealthViewModel.factory(container))
    val commsVm: CommsViewModel = viewModel(factory = CommsViewModel.factory(container))
    val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))

    val dashboardState by dashboardVm.uiState.collectAsStateWithLifecycle()
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()

    val isSettings = currentRoute == SETTINGS_ROUTE
    val isDashboard = currentRoute == BottomNavDestination.DASHBOARD.route

    val currentTitle = when (currentRoute) {
        BottomNavDestination.DASHBOARD.route -> greetingForNow()
        BottomNavDestination.FINANCE.route -> "Finance"
        BottomNavDestination.FOOD.route -> "Food & Calories"
        BottomNavDestination.HEALTH.route -> "Health"
        BottomNavDestination.COMMS.route -> "Communications"
        SETTINGS_ROUTE -> "Settings"
        else -> "LifeOS"
    }

    val currentSubtitle = when (currentRoute) {
        BottomNavDestination.DASHBOARD.route -> LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH))
        else -> null
    }

    fun navigateTopLevel(dest: BottomNavDestination) {
        if (currentRoute != dest.route) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = currentTitle,
                                style = if (isDashboard) {
                                    MaterialTheme.typography.headlineSmall
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            if (currentSubtitle != null) {
                                Text(
                                    text = currentSubtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        scrolledContainerColor = colors.surface,
                        titleContentColor = colors.textPrimary,
                        actionIconContentColor = colors.textPrimary,
                        navigationIconContentColor = colors.textPrimary,
                    ),
                    navigationIcon = {
                        if (isSettings) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    navController.popBackStack()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                )
                            }
                        }
                    },
                    actions = {
                        if (!isSettings) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(end = 8.dp),
                            ) {
                                ThemeModeToggleButton(
                                    themeMode = themeMode,
                                    onToggle = themeViewModel::cycleThemeMode,
                                )
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        navController.navigate(SETTINGS_ROUTE)
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(colors.elevatedSurface),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Settings",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    },
                )
                if (!isDashboard) {
                    HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.65f))
                }
            }
        },
        bottomBar = {
            if (!isSettings) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = colors.border)
                    NavigationBar(
                        containerColor = colors.surface,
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
                                                Badge(
                                                    containerColor = colors.negative,
                                                    contentColor = Color.White,
                                                ) {
                                                    Text(
                                                        text = dashboardState.unreadMessagesCount
                                                            .coerceAtMost(99)
                                                            .toString(),
                                                        style = MaterialTheme.typography.labelSmall.tabular(),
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
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.accent,
                                    selectedTextColor = colors.accent,
                                    indicatorColor = colors.accent.copy(
                                        alpha = if (colors.isDark) 0.16f else 0.12f,
                                    ),
                                    unselectedIconColor = colors.textMuted,
                                    unselectedTextColor = colors.textMuted,
                                ),
                            )
                        }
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
                enterTransition = { fadeIn(animationSpec = tween(180)) },
                exitTransition = { fadeOut(animationSpec = tween(150)) },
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
                    SettingsScreen(
                        viewModel = settingsVm,
                        isConnectingGoogle = isConnectingGoogle,
                        googleConnectError = googleConnectError,
                        onConnectGoogleClick = onConnectGoogleClick,
                    )
                }
            }
        }
    }
}

private fun greetingForNow(): String {
    return when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        in 18..21 -> "Good evening"
        else -> "Good night"
    }
}
