package com.appibrium.ipcallbd.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.appibrium.ipcallbd.IpCallApp

/** Answer / decline tapped on the incoming-call notification. */
class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val engine = IpCallApp.instance.container.sip
        when (intent.action) {
            ACTION_ANSWER -> {
                engine.answer()
                // Answering from the shade leaves the user on the lock screen or
                // whatever app they were in, with a live call and nowhere to hang
                // up from — so bring the in-call window up with it.
                context.startActivity(
                    Intent(context, InCallActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            ACTION_DECLINE -> engine.decline()
        }
        CallNotifications.clearIncoming(context)
    }

    companion object {
        const val ACTION_ANSWER = "com.appibrium.ipcallbd.ANSWER"
        const val ACTION_DECLINE = "com.appibrium.ipcallbd.DECLINE"
    }
}
