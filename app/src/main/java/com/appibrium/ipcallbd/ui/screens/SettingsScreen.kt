package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.theme.Brand
import com.appibrium.ipcallbd.ui.theme.ThemeMode

/**
 * Account state, appearance and sign-out. Not one of the seven approved design
 * screens — it exists because logout and the theme toggle had no entry point at
 * all. Worth checking against the design file before release.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val account by vm.account.collectAsStateWithLifecycle()
    val registration by vm.registration.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    var confirmSignOut by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.background,
                    titleContentColor = scheme.onBackground,
                    navigationIconContentColor = scheme.onBackground,
                ),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            SettingsSection("ACCOUNT")
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(scheme.surface, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val (statusLabel, statusColor) = when (registration) {
                    RegistrationState.OK -> "Registered" to Brand.Positive
                    RegistrationState.PROGRESS -> "Connecting…" to scheme.secondary
                    else -> "Offline" to scheme.error
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        account?.username ?: "Not signed in",
                        fontSize = 20.sp, color = scheme.onSurface, modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(8.dp).background(statusColor, CircleShape))
                        Text(statusLabel, fontSize = 13.sp, color = scheme.onSurfaceVariant)
                    }
                }
                account?.let {
                    SettingsRow("Domain", it.domain)
                    SettingsRow("Transport", it.transport.name)
                    SettingsRow(
                        "Server",
                        if (it.transport.name == "WSS") it.wsUrl.orEmpty() else "${it.domain}:${it.port}",
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            SettingsSection("APPEARANCE")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val options = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                options.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = themeMode == option,
                        onClick = { vm.setThemeMode(option) },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    ) {
                        Text(option.name.lowercase().replaceFirstChar { it.uppercase() })
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
            OutlinedButton(
                onClick = { confirmSignOut = true },
                enabled = account != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.error),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Sign out", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "IP CALL BD · v1.0.0",
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = scheme.surface,
            title = { Text("Sign out?") },
            text = {
                Text(
                    "You will stop receiving calls on this device until you sign in again. " +
                        "Your call history stays on the phone."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmSignOut = false; vm.logout(); onBack() }) {
                    Text("Sign out", color = scheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsSection(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

@Composable
private fun SettingsRow(label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 14.sp, color = scheme.onSurfaceVariant)
        Text(value, fontSize = 14.sp, color = scheme.onSurface)
    }
}
