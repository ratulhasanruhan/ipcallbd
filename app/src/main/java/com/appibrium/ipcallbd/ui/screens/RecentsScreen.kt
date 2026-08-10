package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.core.CallDirection
import com.appibrium.ipcallbd.data.db.CallLogEntity
import com.appibrium.ipcallbd.ui.components.Avatar
import com.appibrium.ipcallbd.ui.theme.LocalCallColors
import com.appibrium.ipcallbd.ui.viewmodel.DialerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecentsScreen(vm: DialerViewModel) {
    var missedOnly by remember { mutableStateOf(false) }
    val all by vm.recents.collectAsState()
    val missed by vm.missed.collectAsState()
    val entries = if (missedOnly) missed else all
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(scheme.background)) {
        Text(
            "Recents", fontSize = 26.sp, color = scheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 10.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 20.dp, bottom = 12.dp),
        ) {
            FilterChip("All", !missedOnly) { missedOnly = false }
            FilterChip("Missed", missedOnly) { missedOnly = true }
        }

        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No calls yet", color = extras.textFaint, fontSize = 15.sp)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(entries, key = { it.id }) { entry -> RecentRow(entry) { vm.call(entry.number) } }
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) scheme.primary.copy(alpha = 0.18f) else scheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Text(label, color = if (selected) extras.accent else extras.textMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RecentRow(entry: CallLogEntity, onCall: () -> Unit) {
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme
    val missed = entry.direction == CallDirection.MISSED
    val title = entry.displayName ?: entry.number

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onCall).padding(horizontal = 20.dp, vertical = 11.dp),
    ) {
        Avatar(initials = title.take(2).uppercase(), seed = entry.number.hashCode())
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = if (missed) extras.negative else scheme.onBackground)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    when (entry.direction) {
                        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                    },
                    contentDescription = entry.direction.name,
                    tint = if (missed) extras.negative else extras.textMuted,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(durationLabel(entry), fontSize = 13.sp, color = extras.textMuted)
            }
        }
        Text(timeLabel(entry.startedAtMs), fontSize = 12.sp, color = extras.textFaint)
        Spacer(Modifier.width(14.dp))
        Icon(Icons.Filled.Call, "Call back", tint = extras.accent, modifier = Modifier.size(22.dp))
    }
}

private fun durationLabel(entry: CallLogEntity): String = when {
    entry.direction == CallDirection.MISSED -> "Missed"
    entry.durationSec >= 60 -> (entry.durationSec / 60).toString() + " min"
    else -> entry.durationSec.toString() + " sec"
}

private fun timeLabel(ms: Long): String =
    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ms))
