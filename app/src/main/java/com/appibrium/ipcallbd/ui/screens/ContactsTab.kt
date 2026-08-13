package com.appibrium.ipcallbd.ui.screens

import android.Manifest
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appibrium.ipcallbd.core.Contact
import com.appibrium.ipcallbd.ui.MainViewModel
import com.appibrium.ipcallbd.ui.components.Avatar
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

/** Screen 4 — device contacts, favourites row on top. */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ContactsTab(vm: MainViewModel) {
    val permission = rememberPermissionState(Manifest.permission.READ_CONTACTS)
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val loading by vm.contactsLoading.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme

    // RuntimePermissionGate already asks on first composition of the home screen,
    // so this only reloads once the answer arrives rather than prompting again.
    LaunchedEffect(permission.status.isGranted) {
        if (permission.status.isGranted) vm.loadContacts()
    }

    if (!permission.status.isGranted) {
        EmptyState(
            icon = Icons.Filled.PersonOff,
            title = "Contacts are turned off",
            body = "IP CALL BD needs access to your contacts to show names and favourites " +
                "instead of bare numbers. You can still dial manually without it.",
            actionLabel = "Allow access",
            onAction = { permission.launchPermissionRequest() },
        )
        return
    }

    val filtered = remember(contacts, query) {
        if (query.isBlank()) contacts
        else contacts.filter { it.name.contains(query, true) || it.number.contains(query) }
    }
    val favorites = remember(contacts) { contacts.filter { it.favorite }.take(8) }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search contacts") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        )

        when {
            loading && contacts.isEmpty() ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = scheme.primary)
                }

            contacts.isEmpty() -> EmptyState(
                icon = Icons.Filled.ContactPage,
                title = "No contacts yet",
                body = "Contacts saved on this phone will appear here.",
            )

            filtered.isEmpty() -> EmptyState(
                icon = Icons.Filled.SearchOff,
                title = "No matches",
                body = "Nothing in your contacts matches \"$query\".",
            )

            else -> Column {
                if (favorites.isNotEmpty() && query.isBlank()) {
                    SectionLabel("FAVORITES", scheme.secondary)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.padding(bottom = 14.dp),
                    ) {
                        items(favorites, key = { it.number }) { c ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { vm.call(c.number) },
                            ) {
                                Avatar(c.initials, c.number, size = 56.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    c.name.substringBefore(" "),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                SectionLabel("ALL CONTACTS · " + filtered.size, scheme.onSurfaceVariant)
                LazyColumn {
                    items(filtered, key = { it.number }) { c -> ContactRow(c) { vm.call(c.number) } }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, color: Color) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = color,
        modifier = Modifier.padding(start = 20.dp, top = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun ContactRow(contact: Contact, onCall: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onCall).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Avatar(contact.initials, contact.number)
        Column {
            Text(contact.name, fontSize = 16.sp, color = scheme.onBackground)
            Text(contact.number, fontSize = 13.sp, color = scheme.onSurfaceVariant)
        }
    }
}

/** Shared placeholder for the "nothing to show, and here is why" cases. */
@Composable
internal fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 19.sp, color = scheme.onBackground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            fontSize = 14.sp,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
            ) { Text(actionLabel, fontWeight = FontWeight.Medium) }
        }
    }
}
