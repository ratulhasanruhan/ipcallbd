package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.core.ActiveCall
import com.appibrium.ipcallbd.core.CallState
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.components.Avatar
import kotlinx.coroutines.delay

/** Screen 6 — active call with mute / keypad / speaker / add / hold / audio route. */
@Composable
fun InCallScreen(vm: MainViewModel, call: ActiveCall) {
    val scheme = MaterialTheme.colorScheme
    val name = call.remoteName ?: call.remoteNumber

    // Reset with the call, so a second call does not inherit the first one's
    // keypad state or the tones already sent on it.
    var showKeypad by remember(call.callId) { mutableStateOf(false) }
    var dtmfSent by remember(call.callId) { mutableStateOf("") }

    var elapsed by remember(call.callId) { mutableIntStateOf(0) }
    LaunchedEffect(call.callId, call.state) {
        if (call.state == CallState.CONNECTED) {
            while (true) { delay(1000); elapsed++ }
        }
    }

    Surface(Modifier.fillMaxSize(), color = scheme.background) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(14.dp))
            if (call.encrypted) EncryptionPill()

            Spacer(Modifier.weight(0.7f))
            // Four rows of 84dp keys do not fit alongside the portrait, and the
            // design does not allow shrinking them — so the keypad takes the space
            // the avatar was using, the way every dialer does it.
            if (!showKeypad) {
                Avatar(initials = initialsOf(name), seed = call.remoteNumber, size = 120.dp)
                Spacer(Modifier.height(20.dp))
            }
            Text(name, fontSize = if (showKeypad) 22.sp else 30.sp, color = scheme.onBackground)
            Spacer(Modifier.height(6.dp))
            Text(
                text = dtmfSent.ifEmpty { call.remoteNumber },
                fontSize = 15.sp,
                fontFamily = if (dtmfSent.isEmpty()) FontFamily.Default else FontFamily.Monospace,
                color = if (dtmfSent.isEmpty()) scheme.onSurfaceVariant else scheme.onBackground,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                when (call.state) {
                    CallState.OUTGOING -> "Calling…"
                    CallState.HELD -> "On hold"
                    else -> formatDuration(elapsed)
                },
                fontSize = 17.sp, fontFamily = FontFamily.Monospace, color = scheme.secondary,
            )

            Spacer(Modifier.weight(1f))

            if (showKeypad) {
                InCallKeypad(
                    onDigit = { digit ->
                        vm.dtmf(digit)
                        dtmfSent += digit
                    },
                    onClose = { showKeypad = false },
                )
            } else {
            val controls = listOf(
                Triple(if (call.muted) Icons.Filled.MicOff else Icons.Filled.Mic, "Mute", call.muted),
                Triple(Icons.Filled.Dialpad, "Keypad", false),
                Triple(Icons.AutoMirrored.Filled.VolumeUp, "Speaker", call.speakerOn),
                Triple(Icons.Filled.PersonAdd, "Add call", false),
                Triple(if (call.onHold) Icons.Filled.PlayArrow else Icons.Filled.Pause, "Hold", call.onHold),
                Triple(Icons.Filled.Bluetooth, "Audio", false),
            )
            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                controls.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(34.dp)) {
                        row.forEach { (icon, label, active) ->
                            ControlButton(icon, label, active) {
                                when (label) {
                                    "Mute" -> vm.setMuted(!call.muted)
                                    "Keypad" -> showKeypad = true
                                    "Speaker" -> vm.setSpeaker(!call.speakerOn)
                                    "Hold" -> vm.setHold(!call.onHold)
                                }
                            }
                        }
                    }
                }
            }
            }

            Spacer(Modifier.height(18.dp))
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(scheme.error).clickable { vm.hangup() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.CallEnd, "End call", tint = Color.White, modifier = Modifier.size(32.dp)) }
            Spacer(Modifier.height(34.dp))
        }
    }
}

/**
 * In-call DTMF pad. Each key sends the tone down the established RTP/SIP dialogue
 * immediately — there is no "send" step, because IVR menus expect the tone at the
 * moment the key is pressed.
 */
@Composable
private fun InCallKeypad(onDigit: (Char) -> Unit, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DTMF_KEYS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                row.forEach { (digit, letters) ->
                    DialKey(digit, letters) { onDigit(digit.first()) }
                }
            }
        }
        Text(
            "Hide keypad",
            fontSize = 14.sp,
            color = scheme.secondary,
            modifier = Modifier.clickable(onClick = onClose).padding(8.dp),
        )
    }
}

private val DTMF_KEYS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)

@Composable
private fun ControlButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(70.dp)) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(if (active) scheme.primary else scheme.surface)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, tint = if (active) scheme.onPrimary else scheme.onSurface, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, fontSize = 12.sp, color = scheme.onSurfaceVariant)
    }
}

private fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return m.toString().padStart(2, '0') + ":" + s.toString().padStart(2, '0')
}
