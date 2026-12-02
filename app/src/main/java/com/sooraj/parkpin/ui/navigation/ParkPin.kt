package com.sooraj.parkpin.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.sooraj.parkpin.ui.ai.AiAssistantScreen
import com.sooraj.parkpin.ui.history.HistoryScreen
import com.sooraj.parkpin.ui.home.HomeScreen
import com.sooraj.parkpin.ui.map.MapScreen
import com.sooraj.parkpin.ui.profile.ProfileScreen
import com.sooraj.parkpin.ui.theme.*
import com.sooraj.parkpin.ui.vehicle.VehicleManagementScreen

@Composable
fun ParkPinApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = bottomNavItems.any { it.route == currentDestination?.route }

    // Safe bottom-tab switcher: ignores duplicate taps mid-transition and preserves tab state
    val navigateToTab: (String) -> Unit = { route ->
        if (currentDestination?.route != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // Lifecycle-guarded push for sub-screens (prevents double-tap duplicate screens)
    val navigateSingleTop: (String) -> Unit = { route ->
        val isResumed = navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED
        if (isResumed && currentDestination?.route != route) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        containerColor = SurfaceBackground,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    modifier = Modifier.shadow(12.dp),
                    containerColor = Color.White,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(screen.route) },
                            icon = {
                                val icon = if (selected) screen.selectedIcon else screen.unselectedIcon
                                if (icon != null) {
                                    Icon(imageVector = icon, contentDescription = screen.title)
                                }
                            },
                            label = {
                                Text(
                                    text = screen.title,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VioletPrimary,
                                selectedTextColor = VioletPrimary,
                                indicatorColor = VioletContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToMap = { navigateToTab(Screen.Map.route) },
                    onNavigateToVehicles = { navigateSingleTop(Screen.Vehicles.route) },
                    onNavigateToHistory = { navigateToTab(Screen.History.route) },
                    onNavigateToAi = { navigateToTab(Screen.Ai.route) }
                )
            }
            composable(Screen.Map.route) { MapScreen() }
            composable(Screen.History.route) { HistoryScreen() }
            composable(Screen.Ai.route) { AiAssistantScreen() }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onManageVehicles = { navigateSingleTop(Screen.Vehicles.route) }
                )
            }
            composable(Screen.Vehicles.route) {
                VehicleManagementScreen(
                    onBack = {
                        val isResumed = navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED
                        if (isResumed) {
                            navController.popBackStack()
                        }
                    }
                )
            }
        }
    }
}