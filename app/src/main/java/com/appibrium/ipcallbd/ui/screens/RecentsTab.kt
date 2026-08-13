package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appibrium.ipcallbd.core.CallDirection
import com.appibrium.ipcallbd.data.db.CallLogEntity
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.components.Avatar
import com.appibrium.ipcallbd.ui.theme.Brand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Screen 3 — call history from Room. */
@Composable
fun RecentsTab(vm: MainViewModel) {
    var missedOnly by rememberSaveable { mutableStateOf(false) }
    val all by vm.callLog.collectAsStateWithLifecycle()
    val missed by vm.missedLog.collectAsStateWithLifecycle()
    val entries = if (missedOnly) missed else all
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        Text(
            "Recents",
            fontSize = 26.sp,
            color = scheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 10.dp),
        )
        Row(Modifier.padding(start = 20.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !missedOnly, onClick = { missedOnly = false }, label = { Text("All") })
            FilterChip(selected = missedOnly, onClick = { missedOnly = true }, label = { Text("Missed") })
        }

        if (entries.isEmpty()) {
            if (missedOnly) {
                EmptyState(
                    icon = Icons.Filled.CheckCircle,
                    title = "No missed calls",
                    body = "Calls you did not pick up will be listed here.",
                )
            } else {
                EmptyState(
                    icon = Icons.Filled.Call,
                    title = "No calls yet",
                    body = "Calls you make and receive will appear here.",
                )
            }
        } else {
            LazyColumn {
                items(entries, key = { it.id }) { entry -> RecentRow(entry) { vm.call(entry.number) } }
            }
        }
    }
}

@Composable
private fun RecentRow(entry: CallLogEntity, onCall: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val missed = entry.direction == CallDirection.MISSED
    val icon = when (entry.direction) {
        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
    }
    val title = entry.displayName ?: entry.number

    Row(
        Modifier.fillMaxWidth().clickable(onClick = onCall).padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Avatar(initials = initialsOf(title), seed = entry.number)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = if (missed) scheme.error else scheme.onBackground)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(icon, null, tint = if (missed) scheme.error else Brand.Positive, modifier = Modifier.size(15.dp))
                Text(durationLabel(entry), fontSize = 13.sp, color = scheme.onSurfaceVariant)
            }
        }
        Text(timeLabel(entry.startedAtMs), fontSize = 12.sp, color = scheme.onSurfaceVariant)
        Icon(Icons.Filled.Call, "Call back", tint = scheme.secondary)
    }
}

private fun durationLabel(e: CallLogEntity) = when {
    e.direction == CallDirection.MISSED -> "Missed"
    e.durationSec >= 60 -> (e.durationSec / 60).toString() + " min"
    else -> e.durationSec.toString() + " sec"
}

private fun timeLabel(ms: Long): String {
    val day = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    return if (day.format(Date(ms)) == day.format(Date())) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))
    } else {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ms))
    }
}
