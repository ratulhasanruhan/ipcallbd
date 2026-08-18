package com.appibrium.ipcallbd.sip

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.MainActivity
import com.appibrium.ipcallbd.R
import com.appibrium.ipcallbd.call.CallNotifications
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.telecom.TelecomBridge
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Long-running foreground service. Keeps the SIP registration alive so incoming
 * calls arrive while the app is backgrounded. Battery optimization must be
 * disabled for this to survive Doze on most OEM builds — see BatteryOptimization.
 */
class SipService : LifecycleService() {

    private val engine by lazy { (application as IpCallApp).container.sip }
    private val accounts by lazy { (application as IpCallApp).container.accounts }

    /** Last registration state, so re-entering the foreground keeps the right text. */
    private var lastState = RegistrationState.PROGRESS

    override fun onCreate() {
        super.onCreate()
        if (!goForeground(inCall = false)) {
            // API 31+ can refuse a background foreground-service start. Bail out
            // rather than let the system kill us with a crash.
            stopSelf()
            return
        }

        engine.onIncomingCall = { number, name ->
            TelecomBridge.reportIncomingCall(this, number, name)
        }
        engine.onCallConnected = {
            CallNotifications.clearIncoming(this)
            goForeground(inCall = true)
            TelecomBridge.reportCallActive()
        }
        engine.onCallEnded = { missed, number, name ->
            CallNotifications.clearIncoming(this)
            if (missed) CallNotifications.showMissed(this, number, name)
            TelecomBridge.reportCallEnded()
            goForeground(inCall = false)
        }
        engine.start()

        // Boot, an FCM wake and a restart after a process kill all start this
        // service without knowing whether anyone is signed in. Holding an ongoing
        // "Offline" notification for a logged-out install is just noise, so bow
        // out as soon as we can see there is no account.
        lifecycleScope.launch {
            if (accounts.account.first() == null) {
                stopSelf()
                return@launch
            }
            accounts.account.filterNotNull().collectLatest { engine.register(it) }
        }
        registerForPush()
        lifecycleScope.launch {
            engine.registration.collectLatest { state ->
                lastState = state
                NotificationManagerCompat.from(this@SipService)
                    .notify(NOTIF_ID, buildNotification(state))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_REFRESH -> lifecycleScope.launch {
                accounts.account.first()?.let { engine.register(it) }
            }
            ACTION_LOGOUT -> {
                engine.unregister()
                stopSelf()
            }
            ACTION_PUSH -> engine.onPushReceived(intent.getStringExtra(EXTRA_CALL_ID))
        }
        return START_STICKY
    }

    /**
     * Asks Firebase for the current token and hands it to the SIP stack, so the
     * REGISTER carries pn- parameters the PBX can push to. Done here rather than
     * only in [com.appibrium.ipcallbd.push.IpCallFirebaseService.onNewToken],
     * which fires once per install — after that the token is only available by
     * asking for it.
     */
    private fun registerForPush() {
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) engine.setPushToken(token)
            }
        }
    }

    override fun onDestroy() {
        engine.stop()
        super.onDestroy()
    }

    /**
     * Enters (or re-enters) the foreground with the narrowest service type that
     * fits the current state.
     *
     * The `microphone` type is a while-in-use type: claiming it from the
     * background — which is exactly what happens on BOOT_COMPLETED and on an FCM
     * wake — is rejected from API 30 up. While we are only holding a
     * registration, `phoneCall` alone is both sufficient and always allowed for
     * an app that holds MANAGE_OWN_CALLS; the mic is only claimed once a call is
     * actually up.
     */
    private fun goForeground(inCall: Boolean): Boolean {
        val type = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> 0
            inCall -> ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL or
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            else -> ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
        }
        return runCatching {
            ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(lastState), type)
        }.isSuccess
    }

    private fun buildNotification(state: RegistrationState): Notification {
        val text = when (state) {
            RegistrationState.OK -> getString(R.string.notif_registered)
            RegistrationState.PROGRESS -> getString(R.string.notif_registering)
            else -> getString(R.string.notif_offline)
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, IpCallApp.CHANNEL_REGISTRATION)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val NOTIF_ID = 1001
        const val ACTION_REFRESH = "com.appibrium.ipcallbd.REFRESH"
        const val ACTION_LOGOUT = "com.appibrium.ipcallbd.LOGOUT"
        const val ACTION_PUSH = "com.appibrium.ipcallbd.PUSH"
        const val EXTRA_CALL_ID = "call_id"

        fun start(context: Context, action: String? = null, callId: String? = null) {
            val intent = Intent(context, SipService::class.java).apply {
                this.action = action
                callId?.let { putExtra(EXTRA_CALL_ID, it) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
