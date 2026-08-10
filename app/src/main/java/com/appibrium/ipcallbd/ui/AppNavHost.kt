package com.appibrium.ipcallbd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.appibrium.ipcallbd.ui.screens.HomeScreen
import com.appibrium.ipcallbd.ui.screens.LoginScreen

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
}

@Composable
fun AppNavHost(vm: MainViewModel) {
    val nav = rememberNavController()
    val loggedIn by vm.isLoggedIn.collectAsStateWithLifecycle()

    NavHost(nav, startDestination = if (loggedIn) Routes.HOME else Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(vm) {
                nav.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
            }
        }
        composable(Routes.HOME) { HomeScreen(vm) }
    }
}
