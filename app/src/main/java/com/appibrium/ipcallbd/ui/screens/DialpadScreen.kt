package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.ui.components.StatusPill
import com.appibrium.ipcallbd.ui.theme.LocalCallColors
import com.appibrium.ipcallbd.ui.viewmodel.DialerViewModel

private val KEYS = listOf(
    '1' to "", '2' to "ABC", '3' to "DEF",
    '4' to "GHI", '5' to "JKL", '6' to "MNO",
    '7' to "PQRS", '8' to "TUV", '9' to "WXYZ",
    '*' to "", '0' to "+", '#' to "",
)

/** Oversized keys: 84dp targets, well above the 48dp minimum, for one-handed dialling. */
private const val KEY_SIZE = 84

@Composable
fun DialpadScreen(vm: DialerViewModel) {
    val number by vm.number.collectAsState()
    val registration by vm.registration.collectAsState()
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(scheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                text = when (registration) {
                    RegistrationState.OK -> "Registered"
                    RegistrationState.PROGRESS -> "Connecting…"
                    else -> "Offline"
                },
                dotColor = if (registration == RegistrationState.OK) extras.positive else extras.negative,
            )
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = number.ifEmpty { "Enter number" },
                color = if (number.isEmpty()) extras.textFaint else scheme.onBackground,
                fontSize = if (number.length > 13) 26.sp else 34.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (number.isNotEmpty()) {
                Spacer(Modifier.width(14.dp))
                Icon(
                    Icons.AutoMirrored.Filled.Backspace, "Backspace",
                    tint = extras.textMuted,
                    modifier = Modifier.size(26.dp).clickable { vm.backspace() },
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        ) {
            KEYS.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    row.forEach { (digit, letters) ->
                        DialKey(digit, letters) { vm.press(digit) }
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().padding(bottom = 18.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(scheme.primary)
                    .clickable { vm.call() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Call, "Call", tint = scheme.onPrimary, modifier = Modifier.size(34.dp))
            }
        }
    }
}

@Composable
private fun DialKey(digit: Char, letters: String, onClick: () -> Unit) {
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .size(KEY_SIZE.dp)
            .clip(CircleShape)
            .background(scheme.surface)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(digit.toString(), fontSize = 34.sp, color = scheme.onSurface)
        if (letters.isNotEmpty()) {
            Text(letters, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = extras.textMuted)
        } else {
            Spacer(Modifier.height(12.dp))
        }
    }
}
