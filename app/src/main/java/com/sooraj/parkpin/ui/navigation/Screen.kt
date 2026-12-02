package com.sooraj.parkpin.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null
) {
    data object Home : Screen("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    data object Map : Screen("map", "Map", Icons.Filled.Map, Icons.Outlined.Map)
    data object History : Screen("history", "History", Icons.Filled.History, Icons.Outlined.History)
    data object Ai : Screen("ai", "AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
    data object Profile : Screen("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
    data object Vehicles : Screen("vehicles", "My Vehicles")
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Map,
    Screen.History,
    Screen.Ai,
    Screen.Profile
)