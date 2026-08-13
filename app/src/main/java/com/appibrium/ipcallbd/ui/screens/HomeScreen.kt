package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appibrium.ipcallbd.core.CallState
import com.appibrium.ipcallbd.ui.MainViewModel

private enum class Tab(val label: String, val icon: ImageVector) {
    DIALPAD("Dialpad", Icons.Filled.Dialpad),
    RECENTS("Recents", Icons.Filled.History),
    CONTACTS("Contacts", Icons.Filled.Group),
}

/** Screens 2-4 plus the in-app call overlays (5-6) and the battery dialog (7). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: MainViewModel, onOpenSettings: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.DIALPAD) }
    val call by vm.activeCall.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            // Not in the approved seven-screen design — added because settings had
            // no entry point. The dialpad keys stay 84dp; the number display above
            // them absorbs the height, since it is the weighted row.
            TopAppBar(
                title = { Text(tab.label, fontSize = 20.sp) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.background,
                    titleContentColor = scheme.onBackground,
                    actionIconContentColor = scheme.onSurfaceVariant,
                ),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = scheme.surfaceVariant) {
                Tab.entries.forEach { entry ->
                    NavigationBarItem(
                        selected = tab == entry,
                        onClick = { tab = entry },
                        icon = { Icon(entry.icon, entry.label) },
                        label = { Text(entry.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = scheme.secondary,
                            indicatorColor = scheme.primary.copy(alpha = 0.18f),
                            selectedTextColor = scheme.onBackground,
                            unselectedIconColor = scheme.onSurfaceVariant,
                            unselectedTextColor = scheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().background(scheme.background)) {
            when (tab) {
                Tab.DIALPAD -> DialpadTab(vm)
                Tab.RECENTS -> RecentsTab(vm)
                Tab.CONTACTS -> ContactsTab(vm)
            }
            RuntimePermissionGate()
            BatteryOptimizationGate()
        }
    }

    // In-app call surfaces; the lock-screen presentation is handled by Telecom
    // + IncomingCallActivity, this covers the foreground case.
    call?.let { active ->
        when (active.state) {
            CallState.INCOMING -> IncomingCallScreen(active, onAnswer = vm::answer, onDecline = vm::decline)
            CallState.OUTGOING, CallState.CONNECTED, CallState.HELD -> InCallScreen(vm, active)
            else -> Unit
        }
    }
}
