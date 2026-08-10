package com.appibrium.ipcallbd.call

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import com.appibrium.ipcallbd.core.ActiveCall
import com.appibrium.ipcallbd.core.CallDirection
import com.appibrium.ipcallbd.core.CallState
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.screens.IncomingCallScreen
import com.appibrium.ipcallbd.ui.theme.IpCallTheme

/**
 * Full-screen incoming call over the keyguard. Used on API 24/25 and as a
 * fallback when TelecomManager refuses the call (e.g. account not enabled).
 */
class IncomingCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()

        val number = intent.getStringExtra(EXTRA_NUMBER).orEmpty()
        val name = intent.getStringExtra(EXTRA_NAME)

        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory)
            val live by vm.activeCall.collectAsStateWithLifecycle()
            val call = live ?: ActiveCall(
                callId = number,
                remoteNumber = number,
                remoteName = name,
                state = CallState.INCOMING,
                direction = CallDirection.INCOMING,
            )
            IpCallTheme {
                IncomingCallScreen(
                    call = call,
                    onAnswer = { vm.answer(); startInCall(); finish() },
                    onDecline = { vm.decline(); finish() },
                )
            }
        }
    }

    private fun startInCall() {
        startActivity(android.content.Intent(this, InCallActivity::class.java))
    }

    @Suppress("DEPRECATION")
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    companion object {
        const val EXTRA_NUMBER = "number"
        const val EXTRA_NAME = "name"
    }
}
