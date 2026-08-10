package com.appibrium.ipcallbd.util

import android.Manifest
import android.os.Build

/**
 * The dangerous permissions the app actually asks for at runtime.
 *
 * MANAGE_OWN_CALLS is deliberately absent: it is a normal permission, granted at
 * install time, so requesting it here would be a no-op.
 */
object Permissions {
    val runtime: List<String> = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.READ_CONTACTS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(Manifest.permission.BLUETOOTH_CONNECT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
}
