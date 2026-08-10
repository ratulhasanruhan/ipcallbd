package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.appibrium.ipcallbd.util.BatteryOptimization

/**
 * Screen 7 — battery optimization dialog. Shown once per session when the app is
 * still subject to Doze; without the exemption the SIP registration lapses and
 * incoming calls are missed.
 */
@Composable
fun BatteryOptimizationGate() {
    val context = LocalContext.current
    var dismissed by rememberSaveable { mutableStateOf(false) }
    var needed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { needed = !BatteryOptimization.isIgnoring(context) }
    if (dismissed || !needed) return

    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { dismissed = true },
        shape = RoundedCornerShape(28.dp),
        containerColor = scheme.surface,
        icon = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.BatteryAlert, null, tint = scheme.secondary, modifier = Modifier.size(30.dp))
            }
        },
        title = { Text("Keep IP CALL BD connected", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Text(
                "Android may pause IP CALL BD in the background to save battery, which can make you miss incoming calls. " +
                    "Allow it to ignore battery optimization to stay registered with your SIP server."
            )
        },
        confirmButton = {
            TextButton(onClick = { BatteryOptimization.request(context); dismissed = true }) { Text("Allow") }
        },
        dismissButton = {
            TextButton(onClick = { dismissed = true }) { Text("Not now") }
        },
    )
}
