package com.appibrium.ipcallbd.call

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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

            // The intent extras only stand in for the window between this activity
            // starting and the engine's first emission — a placeholder, not a
            // source of truth.
            var seenLiveCall by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(live) { if (live != null) seenLiveCall = true }

            // The caller gave up, or the call was answered elsewhere (the
            // notification action, a Bluetooth headset, the system UI). Either way
            // there is no longer anything to accept here.
            LaunchedEffect(live, seenLiveCall) {
                if (seenLiveCall && live == null) finish()
            }

            val call = live ?: ActiveCall(
                callId = number,
                remoteNumber = number,
                remoteName = name,
                state = CallState.INCOMING,
                direction = CallDirection.INCOMING,
            )

            // Once the call is up this window has served its purpose, whoever
            // answered it.
            LaunchedEffect(call.state) {
                if (call.state == CallState.CONNECTED) { startInCall(); finish() }
            }

            IpCallTheme {
                IncomingCallScreen(
                    call = call,
                    onAnswer = { CallNotifications.clearIncoming(this); vm.answer() },
                    onDecline = { CallNotifications.clearIncoming(this); vm.decline(); finish() },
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
