package com.trident.telemetry

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.trident.telemetry.ui.navigation.TelemetryBottomBar
import com.trident.telemetry.ui.navigation.TelemetryDestination
import com.trident.telemetry.ui.onboarding.OnboardingScreen
import com.trident.telemetry.ui.onboarding.PermissionViewModel
import com.trident.telemetry.ui.screens.analytics.AnalyticsScreen
import com.trident.telemetry.ui.screens.drawer.AppDrawerScreen
import com.trident.telemetry.ui.screens.home.HomeScreen
import com.trident.telemetry.ui.screens.logs.AllLogsScreen
import com.trident.telemetry.ui.screens.storage.StorageScreen
import com.trident.telemetry.ui.theme.DeepSlate
import com.trident.telemetry.ui.theme.TelemetryTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            TelemetryTheme {
                TelemetryRoot()
            }
        }
    }
}

@Composable
private fun TelemetryRoot(
    permissionViewModel: PermissionViewModel = hiltViewModel()
) {
    val permissionState by permissionViewModel.state.collectAsStateWithLifecycle()

    // Re-check Usage access / default-launcher status every time we resume (e.g. back from Settings).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionViewModel.refresh()
    }

    if (!permissionState.isReady) {
        OnboardingScreen(
            state = permissionState,
            usageAccessAction = permissionViewModel.usageAccessAction(),
            homeSettingsAction = permissionViewModel.homeSettingsAction()
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val current = TelemetryDestination.fromRoute(currentRoute)

    Scaffold(
        containerColor = DeepSlate,
        bottomBar = {
            TelemetryBottomBar(
                current = current,
                onSelect = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TelemetryDestination.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .padding(innerPadding)
        ) {
            composable(TelemetryDestination.HOME.route) {
                HomeScreen(onNavigateToStorage = {
                    navController.navigate(TelemetryDestination.STORAGE.route) {
                        launchSingleTop = true
                    }
                })
            }
            composable(TelemetryDestination.LOGS.route) { AllLogsScreen() }
            composable(TelemetryDestination.DRAWER.route) { AppDrawerScreen() }
            composable(TelemetryDestination.STORAGE.route) { StorageScreen() }
            composable(TelemetryDestination.ANALYTICS.route) { AnalyticsScreen() }
        }
    }
}
