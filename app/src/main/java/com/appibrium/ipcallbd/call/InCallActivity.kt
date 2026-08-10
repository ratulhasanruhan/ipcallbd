package com.appibrium.ipcallbd.call

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.screens.InCallScreen
import com.appibrium.ipcallbd.ui.theme.IpCallTheme

/** Standalone in-call window, used when the call is answered from the lock screen. */
class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory)
            val call by vm.activeCall.collectAsStateWithLifecycle()
            IpCallTheme {
                call?.let { InCallScreen(vm, it) } ?: finish()
            }
        }
    }
}
