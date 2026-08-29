package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.core.ActiveCall
import com.appibrium.ipcallbd.core.AppAudioDevice
import com.appibrium.ipcallbd.core.CallQuality
import com.appibrium.ipcallbd.core.CallState
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.components.Avatar
import com.appibrium.ipcallbd.ui.theme.Brand
import kotlinx.coroutines.delay

/** Screen 6 — active call with mute / keypad / speaker / add / hold / audio route. */
@Composable
fun InCallScreen(vm: MainViewModel, call: ActiveCall) {
    val scheme = MaterialTheme.colorScheme
    val name = call.remoteName ?: call.remoteNumber

    var showKeypad by remember(call.callId) { mutableStateOf(false) }
    var dtmfSent by remember(call.callId) { mutableStateOf("") }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showAddCallDialog by remember { mutableStateOf(false) }
    var addCallInput by remember { mutableStateOf("") }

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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (call.encrypted) EncryptionPill()
                if (call.state == CallState.CONNECTED) {
                    QualityPill(call.quality)
                }
            }

            Spacer(Modifier.weight(0.7f))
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
                val isBluetooth = call.audioDevice == AppAudioDevice.BLUETOOTH
                val controls = listOf(
                    Triple(if (call.muted) Icons.Filled.MicOff else Icons.Filled.Mic, "Mute", call.muted),
                    Triple(Icons.Filled.Dialpad, "Keypad", false),
                    Triple(Icons.AutoMirrored.Filled.VolumeUp, "Speaker", call.speakerOn),
                    Triple(Icons.Filled.PersonAdd, "Add call", false),
                    Triple(if (call.onHold) Icons.Filled.PlayArrow else Icons.Filled.Pause, "Hold", call.onHold),
                    Triple(if (isBluetooth) Icons.Filled.Bluetooth else Icons.Filled.PhoneAndroid, "Audio", isBluetooth),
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
                                        "Add call" -> showAddCallDialog = true
                                        "Audio" -> showAudioDialog = true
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

    if (showAudioDialog) {
        AlertDialog(
            onDismissRequest = { showAudioDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = scheme.surface,
            title = { Text("Select Audio Route") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    call.availableAudioDevices.forEach { device ->
                        val selected = call.audioDevice == device
                        val icon = when (device) {
                            AppAudioDevice.EARPIECE -> Icons.Filled.PhoneAndroid
                            AppAudioDevice.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
                            AppAudioDevice.BLUETOOTH -> Icons.Filled.Bluetooth
                            AppAudioDevice.HEADSET -> Icons.Filled.Headset
                        }
                        val title = when (device) {
                            AppAudioDevice.EARPIECE -> "Phone earpiece"
                            AppAudioDevice.SPEAKER -> "Speakerphone"
                            AppAudioDevice.BLUETOOTH -> "Bluetooth device"
                            AppAudioDevice.HEADSET -> "Wired headset"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) scheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable {
                                    vm.setAudioDevice(device)
                                    showAudioDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(icon, null, tint = if (selected) scheme.primary else scheme.onSurface)
                            Text(
                                title,
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) scheme.primary else scheme.onSurface,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioDialog = false }) { Text("Done") }
            },
        )
    }

    if (showAddCallDialog) {
        AlertDialog(
            onDismissRequest = { showAddCallDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = scheme.surface,
            title = { Text("Add call") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "The current call will be placed on hold.",
                        fontSize = 13.sp,
                        color = scheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = addCallInput,
                        onValueChange = { addCallInput = it },
                        label = { Text("Enter number or extension") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = addCallInput.trim()
                        if (target.isNotEmpty()) {
                            vm.setHold(true)
                            vm.call(target)
                            showAddCallDialog = false
                            addCallInput = ""
                        }
                    },
                    enabled = addCallInput.isNotBlank(),
                ) {
                    Text("Call", color = scheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddCallDialog = false
                    addCallInput = ""
                }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun QualityPill(quality: CallQuality?) {
    val scheme = MaterialTheme.colorScheme
    val codec = quality?.codec ?: "Opus"
    Row(
        Modifier.clip(CircleShape).background(scheme.surface).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Brand.Positive))
        Text(codec, fontSize = 12.sp, color = scheme.onSurfaceVariant)
    }
}

/** In-call DTMF pad. */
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
                    DialKey(
                        digit = digit,
                        letters = letters,
                        onClick = { onDigit(digit.first()) },
                    )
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
