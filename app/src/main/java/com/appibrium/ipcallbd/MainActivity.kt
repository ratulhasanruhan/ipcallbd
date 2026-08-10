package com.appibrium.ipcallbd

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.appibrium.ipcallbd.sip.SipService
import com.appibrium.ipcallbd.telecom.PhoneAccountRegistrar
import com.appibrium.ipcallbd.ui.AppNavHost
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.theme.IpCallTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PhoneAccountRegistrar.register(this)
        }

        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory)
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val loggedIn by vm.isLoggedIn.collectAsStateWithLifecycle()

            // The registration service holds an ongoing notification, so it only
            // starts once there is an account for it to register.
            LaunchedEffect(loggedIn) {
                if (loggedIn) SipService.start(this@MainActivity)
            }

            IpCallTheme(mode = themeMode) {
                AppNavHost(vm)
            }
        }
    }
}
