package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.core.ActiveCall
import com.appibrium.ipcallbd.ui.components.Avatar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Screen 5 — incoming call, laid out for the lock screen: clock block at the top,
 * caller in the middle, oversized answer/decline at thumb height.
 * Hosted either inside the app (foreground) or by IncomingCallActivity over the keyguard.
 */
@Composable
fun IncomingCallScreen(call: ActiveCall, onAnswer: () -> Unit, onDecline: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val name = call.remoteName ?: call.remoteNumber

    Surface(Modifier.fillMaxSize(), color = scheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to scheme.primary.copy(alpha = 0.12f),
                        0.6f to scheme.background,
                    )
                )
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Icon(Icons.Filled.Lock, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                SimpleDateFormat("H:mm", Locale.getDefault()).format(Date()),
                fontSize = 80.sp, fontWeight = FontWeight.Light, color = scheme.onBackground,
            )
            Text(
                SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()),
                fontSize = 15.sp, color = scheme.onSurfaceVariant,
            )

            Spacer(Modifier.weight(0.9f))

            Avatar(initials = initialsOf(name), seed = call.remoteNumber, size = 104.dp)
            Spacer(Modifier.height(16.dp))
            Text(name, fontSize = 30.sp, color = scheme.onBackground)
            Spacer(Modifier.height(6.dp))
            Text("IP CALL BD · " + call.remoteNumber, fontSize = 15.sp, color = scheme.onSurfaceVariant)
            if (call.encrypted) {
                Spacer(Modifier.height(14.dp))
                EncryptionPill()
            }

            Spacer(Modifier.weight(1.1f))

            Row(
                Modifier.fillMaxWidth().widthIn(max = 320.dp).padding(bottom = 44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CallAction("Decline", Icons.Filled.CallEnd, scheme.error.copy(alpha = 0.22f), scheme.error, onDecline)
                CallAction("Answer", Icons.Filled.Call, scheme.primary, scheme.onPrimary, onAnswer)
            }
        }
    }
}

@Composable
private fun CallAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color, fg: Color, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(76.dp).clip(CircleShape).background(bg).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = fg, modifier = Modifier.size(32.dp)) }
        Spacer(Modifier.height(10.dp))
        Text(label, fontSize = 13.sp, color = scheme.onSurfaceVariant)
    }
}

@Composable
fun EncryptionPill() {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.clip(CircleShape).background(scheme.surface).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Filled.Lock, null, tint = com.appibrium.ipcallbd.ui.theme.Brand.Positive, modifier = Modifier.size(15.dp))
        Text("SRTP encrypted", fontSize = 12.sp, color = scheme.onSurfaceVariant)
    }
}

internal fun initialsOf(name: String) = name.trim().split(" ")
    .filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "#" }
