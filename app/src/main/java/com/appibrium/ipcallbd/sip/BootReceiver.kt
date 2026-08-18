package com.appibrium.ipcallbd.sip

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Brings the registration back up after a reboot or an app update. The service
 * stops itself again if nobody is signed in, so this does not need to read the
 * account store from a receiver.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            // An update stops the app's services without restarting them; without
            // this the user is silently unreachable until they next open the app.
            Intent.ACTION_MY_PACKAGE_REPLACED -> SipService.start(context)
        }
    }
}
