package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.ui.theme.LocalCallColors

/** Shown once after login when the app is still battery-optimized. */
@Composable
fun BatteryOptimizationDialog(onAllow: () -> Unit, onDismiss: () -> Unit) {
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extras.dialog,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.BatterySaver, null, tint = extras.accent, modifier = Modifier.size(30.dp))
            }
        },
        title = {
            Text(
                "Keep IP CALL BD connected",
                fontSize = 22.sp, color = scheme.onBackground,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Text(
                "Android may pause IP CALL BD in the background to save battery, which can make you miss incoming calls. " +
                    "Allow it to ignore battery optimization to stay registered with your SIP server.",
                fontSize = 14.sp, color = extras.textMuted, modifier = Modifier.padding(top = 4.dp),
            )
        },
        confirmButton = { TextButton(onClick = onAllow) { Text("Allow", color = scheme.primary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now", color = extras.textMuted) } },
    )
}
