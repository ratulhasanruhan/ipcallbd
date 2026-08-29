package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.ui.MainViewModel

private val KEYS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)

/** Screen 2 — oversized dialpad. Key diameter 84dp per the approved design. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialpadTab(vm: MainViewModel) {
    val input by vm.dialInput.collectAsStateWithLifecycle()
    val registration by vm.registration.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        RegistrationPill(registration, Modifier.padding(top = 14.dp))

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (input.isEmpty()) "Enter number" else formatNumber(input),
                    fontSize = if (input.length > 12) 26.sp else 34.sp,
                    fontFamily = FontFamily.Monospace,
                    color = if (input.isEmpty()) scheme.onSurfaceVariant.copy(alpha = 0.6f) else scheme.onBackground,
                )
                if (input.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = vm::backspace,
                                onLongClick = vm::clearDial,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, "Delete", tint = scheme.onSurfaceVariant)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            KEYS.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    row.forEach { (digit, letters) ->
                        val onLongClick: (() -> Unit)? = if (digit == "0") {
                            { vm.appendDigit('+') }
                        } else null
                        DialKey(
                            digit = digit,
                            letters = letters,
                            onClick = { vm.appendDigit(digit.first()) },
                            onLongClick = onLongClick,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Box(
            Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(scheme.primary)
                .combinedClickable(
                    enabled = input.isNotEmpty(),
                    onClick = { vm.call(input) },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Call, "Call", tint = scheme.onPrimary, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(18.dp))
    }
}

/** Shared with the in-call DTMF keypad. 84dp diameter per the approved design. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DialKey(
    digit: String,
    letters: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(scheme.surface)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(digit, fontSize = 34.sp, color = scheme.onSurface)
        if (letters.isNotEmpty()) {
            Text(letters, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Medium, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
fun RegistrationPill(state: RegistrationState, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (label, dot) = when (state) {
        RegistrationState.OK -> "Registered" to com.appibrium.ipcallbd.ui.theme.Brand.Positive
        RegistrationState.PROGRESS -> "Connecting…" to scheme.secondary
        else -> "Offline" to scheme.error
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(scheme.surface)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = scheme.onSurface)
    }
}

fun formatNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    if (raw.any { it in "*#+" } || digits.length < 7) return raw
    return buildString {
        append("(").append(digits.take(3)).append(") ")
        append(digits.drop(3).take(3)).append(" ")
        append(digits.drop(6))
    }.trim()
}
