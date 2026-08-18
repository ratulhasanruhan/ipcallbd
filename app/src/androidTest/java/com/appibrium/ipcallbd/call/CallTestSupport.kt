package com.appibrium.ipcallbd.call

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry

/** Shared plumbing for the on-device call tests. */
object CallTestSupport {

    val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    val notifications: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    /**
     * In the app this is asked for by RuntimePermissionGate. The test install does
     * not go through it, and without the grant every notify() is dropped by the
     * framework — which is also the honest failure mode on a handset where the
     * user said no.
     */
    fun grantNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
            context.packageName, android.Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    /**
     * Telecom hands the connection back on its own thread and only then calls
     * onShowIncomingCallUi, so the notification lands some time after the report.
     * The poll returns as soon as it does, so the generous ceiling only costs time
     * on failure.
     */
    fun awaitNotification(id: Int, timeoutMs: Long = 20_000L): StatusBarNotification? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            notifications.activeNotifications.firstOrNull { it.id == id }?.let { return it }
            Thread.sleep(100)
        }
        return null
    }
}
