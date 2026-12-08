package com.example.financialcontrolapp.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Dashboard),
    FINANCE("finance", "Finance", Icons.Rounded.AccountBalanceWallet),
    FOOD("food", "Food", Icons.Rounded.Restaurant),
    HEALTH("health", "Health", Icons.Rounded.Favorite),
    COMMS("comms", "Comms", Icons.Rounded.Forum),
}

const val SETTINGS_ROUTE = "settings"
