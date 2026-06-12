package com.phonemaster.ultra.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.phonemaster.ultra.ui.screens.antiTheft.AntiTheftScreen
import com.phonemaster.ultra.ui.screens.applock.AppLockScreen
import com.phonemaster.ultra.ui.screens.appManager.AppManagerScreen
import com.phonemaster.ultra.ui.screens.auth.AuthScreen
import com.phonemaster.ultra.ui.screens.auth.AuthViewModel
import com.phonemaster.ultra.ui.screens.battery.BatteryScreen
import com.phonemaster.ultra.ui.screens.booster.BoosterScreen
import com.phonemaster.ultra.ui.screens.callBlocker.CallBlockerScreen
import com.phonemaster.ultra.ui.screens.cleaner.CleanerScreen
import com.phonemaster.ultra.ui.screens.dataUsage.DataUsageScreen
import com.phonemaster.ultra.ui.screens.home.HomeScreen
import com.phonemaster.ultra.ui.screens.monitor.MonitorScreen
import com.phonemaster.ultra.ui.screens.privacy.PrivacyVaultScreen
import com.phonemaster.ultra.ui.screens.screenTime.ScreenTimeScreen
import com.phonemaster.ultra.ui.screens.security.SecurityScreen
import com.phonemaster.ultra.ui.screens.settings.SettingsScreen
import com.phonemaster.ultra.ui.screens.setup.SetupPinScreen
import com.phonemaster.ultra.ui.screens.storage.StorageScreen
import com.phonemaster.ultra.ui.screens.wifi.WifiAnalyzerScreen
import org.koin.androidx.compose.koinViewModel

sealed class Screen(val route: String) {
    object Auth        : Screen("auth")
    object SetupPin    : Screen("setup_pin")
    object Home        : Screen("home")
    object AppLock     : Screen("app_lock")
    object Cleaner     : Screen("cleaner")
    object Battery     : Screen("battery")
    object Storage     : Screen("storage")
    object Booster     : Screen("booster")
    object Privacy     : Screen("privacy_vault")
    object CallBlocker : Screen("call_blocker")
    object Wifi        : Screen("wifi_analyzer")
    object DataUsage   : Screen("data_usage")
    object AppManager  : Screen("app_manager")
    object ScreenTime  : Screen("screen_time")
    object Security    : Screen("security")
    object AntiTheft   : Screen("anti_theft")
    object Monitor     : Screen("monitor")
    object Settings    : Screen("settings")
}

@Composable
fun PhoneMasterNavHost(
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = koinViewModel()
) {
    val authState by authViewModel.authState.collectAsState()

    val startDestination = when {
        !authState.isPinSet  -> Screen.SetupPin.route
        !authState.isUnlocked -> Screen.Auth.route
        else                  -> Screen.Home.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                tween(250)
            )
        },
        exitTransition  = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(150)) },
        popExitTransition  = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(250)
            )
        }
    ) {
        composable(Screen.SetupPin.route) {
            SetupPinScreen(onPinSet = {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.SetupPin.route) { inclusive = true }
                }
            })
        }
        composable(Screen.Auth.route) {
            AuthScreen(onAuthenticated = {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Auth.route) { inclusive = true }
                }
            })
        }
        composable(Screen.Home.route) {
            HomeScreen(onNavigate = { navController.navigate(it) })
        }
        composable(Screen.AppLock.route) {
            AppLockScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Cleaner.route) {
            CleanerScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Battery.route) {
            BatteryScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Storage.route) {
            StorageScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Booster.route) {
            BoosterScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Privacy.route) {
            PrivacyVaultScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.CallBlocker.route) {
            CallBlockerScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Wifi.route) {
            WifiAnalyzerScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.DataUsage.route) {
            DataUsageScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.AppManager.route) {
            AppManagerScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.ScreenTime.route) {
            ScreenTimeScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Security.route) {
            SecurityScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.AntiTheft.route) {
            AntiTheftScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Monitor.route) {
            MonitorScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
