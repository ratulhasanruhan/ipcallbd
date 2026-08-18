package com.appibrium.ipcallbd.call

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.MainActivity
import com.appibrium.ipcallbd.R

/**
 * Incoming- and missed-call notifications.
 *
 * A self-managed Telecom app owns its own incoming call UI: the system reports the
 * call, takes audio focus and reserves the lock-screen slot, but draws nothing.
 * Posting a high-importance notification with a full-screen intent is the only way
 * to get [IncomingCallActivity] up that survives the background activity-start
 * restrictions from Android 10 onwards — a bare `startActivity` from the SIP
 * service is silently dropped while the app is backgrounded.
 *
 * The channel carries no sound of its own; the ringtone comes from the SIP stack
 * (`Core.isNativeRingingEnabled`) so that it stops exactly when the SIP dialogue
 * does, rather than needing to be cancelled by hand on every terminal state.
 */
object CallNotifications {

    const val INCOMING_ID = 2001
    const val MISSED_ID = 2002

    fun showIncoming(context: Context, number: String, name: String?) {
        val display = name?.takeIf { it.isNotBlank() } ?: number

        val fullScreen = PendingIntent.getActivity(
            context, REQ_FULL_SCREEN,
            Intent(context, IncomingCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(IncomingCallActivity.EXTRA_NUMBER, number)
                putExtra(IncomingCallActivity.EXTRA_NAME, name)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, IpCallApp.CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.notif_incoming_title))
            .setContentText(display)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            // Silent by itself — see the class comment.
            .setSilent(true)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .addAction(
                R.drawable.ic_launcher_foreground,
                context.getString(R.string.action_decline),
                action(context, CallActionReceiver.ACTION_DECLINE, REQ_DECLINE),
            )
            .addAction(
                R.drawable.ic_launcher_foreground,
                context.getString(R.string.action_answer),
                action(context, CallActionReceiver.ACTION_ANSWER, REQ_ANSWER),
            )
            .build()

        notify(context, INCOMING_ID, notification)
    }

    fun clearIncoming(context: Context) {
        NotificationManagerCompat.from(context).cancel(INCOMING_ID)
    }

    fun showMissed(context: Context, number: String, name: String?) {
        val display = name?.takeIf { it.isNotBlank() } ?: number
        val open = PendingIntent.getActivity(
            context, REQ_MISSED, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, IpCallApp.CHANNEL_MISSED)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.notif_missed_title))
            .setContentText(display)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        notify(context, MISSED_ID, notification)
    }

    private fun action(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, CallActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /**
     * POST_NOTIFICATIONS is a runtime permission from API 33 up, and
     * NotificationManagerCompat.notify throws if it was denied. A missing incoming
     * notification is bad, but it is not worth taking the SIP service down with it
     * — the call still rings and Telecom still holds it.
     */
    private fun notify(context: Context, id: Int, notification: Notification) {
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    private const val REQ_FULL_SCREEN = 20
    private const val REQ_ANSWER = 21
    private const val REQ_DECLINE = 22
    private const val REQ_MISSED = 23
}
