package com.appibrium.ipcallbd.call

import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.appibrium.ipcallbd.call.CallTestSupport.awaitNotification
import com.appibrium.ipcallbd.call.CallTestSupport.context
import com.appibrium.ipcallbd.call.CallTestSupport.grantNotifications
import com.appibrium.ipcallbd.call.CallTestSupport.notifications
import com.appibrium.ipcallbd.telecom.PhoneAccountRegistrar
import com.appibrium.ipcallbd.telecom.TelecomBridge
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The outgoing half of the call path, and the regression that came out of it.
 *
 * Two things are checked at once, because the second is only reachable through
 * the first:
 *
 *  - MANAGE_OWN_CALLS alone is enough to place a call. CALL_PHONE and
 *    READ_PHONE_STATE were deliberately dropped as Play-policy sensitive
 *    permissions with no caller here; if that were wrong `placeCall` would throw,
 *    [TelecomBridge.placeOutgoingCall] would report false, and every outgoing call
 *    would quietly take the non-Telecom fallback.
 *
 *  - A dial that the SIP stack cannot send — no Core, or no registered account —
 *    is reported to Telecom as a *failed connection*. Building a connection and
 *    destroying it instead leaves the call wedged in CONNECTING inside
 *    system_server, where it survives an app reinstall and silently blocks every
 *    later call on the phone account. So the proof that it was reported properly
 *    is that an incoming call still gets through afterwards.
 */
@RunWith(AndroidJUnit4::class)
class OutgoingCallFlowTest {

    @Before
    fun registerAccount() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        PhoneAccountRegistrar.register(context)
        grantNotifications()
        notifications.cancelAll()
    }

    @After
    fun hangUp() {
        TelecomBridge.reportCallEnded()
        notifications.cancelAll()
    }

    @Test
    fun failedOutgoingCall_isReportedWithoutWedgingThePhoneAccount() {
        // No Core is running under instrumentation, so SipEngine.call cannot send
        // an INVITE — which is exactly the failure path being exercised.
        assertTrue(
            "Telecom refused placeCall — check the phone account is registered and enabled",
            TelecomBridge.placeOutgoingCall(context, NUMBER),
        )

        // Telecom binds the ConnectionService and collects the failed connection
        // asynchronously; the account is only clear again once it has.
        Thread.sleep(SETTLE_MS)

        TelecomBridge.reportIncomingCall(context, NUMBER, CALLER)
        assertNotNull(
            "no incoming call UI after a failed dial — the phone account is wedged",
            awaitNotification(CallNotifications.INCOMING_ID),
        )
    }

    private companion object {
        const val NUMBER = "8801711223344"
        const val CALLER = "Test Caller"
        const val SETTLE_MS = 5_000L
    }
}
