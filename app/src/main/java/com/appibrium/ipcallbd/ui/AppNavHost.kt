package com.appibrium.ipcallbd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.appibrium.ipcallbd.ui.screens.HomeScreen
import com.appibrium.ipcallbd.ui.screens.LoginScreen
import com.appibrium.ipcallbd.ui.screens.SettingsScreen

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavHost(vm: MainViewModel) {
    val nav = rememberNavController()
    val loggedIn by vm.isLoggedIn.collectAsStateWithLifecycle()
    val currentRoute by nav.currentBackStackEntryAsState()

    // Losing the account — signing out, or a rejected sign-in clearing itself —
    // must drop the whole back stack, otherwise Back returns to a dialpad that
    // can no longer place a call.
    LaunchedEffect(loggedIn) {
        if (!loggedIn && currentRoute?.destination?.route != Routes.LOGIN) {
            nav.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
        }
    }

    NavHost(nav, startDestination = if (loggedIn) Routes.HOME else Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(vm) {
                nav.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
            }
        }
        composable(Routes.HOME) {
            HomeScreen(vm, onOpenSettings = { nav.navigate(Routes.SETTINGS) })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(vm, onBack = { nav.popBackStack() })
        }
    }
}
