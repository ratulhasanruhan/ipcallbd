package com.appibrium.ipcallbd.call

import android.app.NotificationManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.call.CallTestSupport.awaitNotification
import com.appibrium.ipcallbd.call.CallTestSupport.context
import com.appibrium.ipcallbd.call.CallTestSupport.grantNotifications
import com.appibrium.ipcallbd.call.CallTestSupport.notifications
import com.appibrium.ipcallbd.telecom.PhoneAccountRegistrar
import com.appibrium.ipcallbd.telecom.TelecomBridge
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Covers the path a real INVITE takes once SipEngine has seen it: report the call
 * to Telecom, have Telecom build a self-managed connection, and get an incoming
 * call UI on screen.
 *
 * This is the part that cannot be unit tested — a self-managed connection draws
 * nothing by itself, so the only proof that a call is actually presented is a
 * posted notification carrying a full-screen intent.
 */
@RunWith(AndroidJUnit4::class)
class IncomingCallFlowTest {

    @Before
    fun registerAccount() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PhoneAccountRegistrar.register(context)
        }
        grantNotifications()
        // The channels are created by IpCallApp; touching the container makes sure
        // it has run before the first notification is posted.
        assertNotNull(IpCallApp.instance.container)
        notifications.cancelAll()
    }

    @After
    fun hangUp() {
        TelecomBridge.reportCallEnded()
        notifications.cancelAll()
    }

    @Test
    fun reportedIncomingCall_showsFullScreenCallUi() {
        TelecomBridge.reportIncomingCall(context, NUMBER, CALLER)

        val posted = awaitNotification(CallNotifications.INCOMING_ID)
        assertNotNull("no incoming-call notification was posted", posted)

        val notification = posted!!.notification
        assertNotNull(
            "the call UI cannot come up over the lock screen without a full-screen intent",
            notification.fullScreenIntent,
        )
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channelImportance(notification.channelId))
        assertEquals(android.app.Notification.CATEGORY_CALL, notification.category)
        assertTrue("answer and decline must both be offered", notification.actions.size >= 2)
    }

    @Test
    fun missedCall_isReportedOnItsOwnChannel() {
        CallNotifications.showMissed(context, NUMBER, CALLER)

        val posted = awaitNotification(CallNotifications.MISSED_ID)
        assertNotNull("no missed-call notification was posted", posted)
        assertEquals(IpCallApp.CHANNEL_MISSED, posted!!.notification.channelId)
    }

    private fun channelImportance(id: String): Int =
        notifications.getNotificationChannel(id).importance

    private companion object {
        const val NUMBER = "8801711223344"
        const val CALLER = "Test Caller"
    }
}
