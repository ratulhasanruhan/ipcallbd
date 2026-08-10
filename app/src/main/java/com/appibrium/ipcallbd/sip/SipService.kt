package com.appibrium.ipcallbd.sip

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.MainActivity
import com.appibrium.ipcallbd.R
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.telecom.TelecomBridge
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

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIF_ID, buildNotification(RegistrationState.PROGRESS))

        engine.onIncomingCall = { number, name ->
            TelecomBridge.reportIncomingCall(this, number, name)
        }
        engine.onCallEnded = { TelecomBridge.reportCallEnded() }
        engine.start()

        lifecycleScope.launch {
            accounts.account.filterNotNull().collectLatest { engine.register(it) }
        }
        lifecycleScope.launch {
            engine.registration.collectLatest { state ->
                androidx.core.app.NotificationManagerCompat.from(this@SipService)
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
        }
        return START_STICKY
    }

    override fun onDestroy() {
        engine.stop()
        super.onDestroy()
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

        fun start(context: Context, action: String? = null) {
            val intent = Intent(context, SipService::class.java).apply { this.action = action }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
