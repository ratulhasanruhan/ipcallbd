package com.appibrium.ipcallbd.ui.screens

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.appibrium.ipcallbd.util.Permissions

/**
 * Asks for the permissions a call actually needs, once, on first composition of
 * the home screen. Without RECORD_AUDIO the SIP stack registers fine but every
 * call is silent in both directions, so this has to run before the first dial.
 */
@Composable
fun RuntimePermissionGate() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Denials are surfaced by the OS; nothing to do here. */ }

    LaunchedEffect(Unit) {
        val missing = Permissions.runtime.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) launcher.launch(missing.toTypedArray())
    }
}
