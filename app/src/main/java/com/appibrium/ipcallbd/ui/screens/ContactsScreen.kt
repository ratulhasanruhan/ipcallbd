package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.core.Contact
import com.appibrium.ipcallbd.ui.components.Avatar
import com.appibrium.ipcallbd.ui.components.SectionLabel
import com.appibrium.ipcallbd.ui.theme.LocalCallColors
import com.appibrium.ipcallbd.ui.viewmodel.DialerViewModel

@Composable
fun ContactsScreen(vm: DialerViewModel) {
    val contacts by vm.contacts.collectAsState()
    val query by vm.query.collectAsState()
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) { vm.loadContacts() }

    val filtered = contacts.filter {
        query.isBlank() || it.name.contains(query, true) || it.number.contains(query)
    }
    val favorites = contacts.filter { it.favorite }.take(8)

    Column(Modifier.fillMaxSize().background(scheme.background)) {
        TextField(
            value = query,
            onValueChange = vm::onQuery,
            placeholder = { Text("Search contacts", color = extras.textFaint) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = extras.textMuted) },
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = scheme.surface,
                unfocusedContainerColor = scheme.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        )

        if (favorites.isNotEmpty() && query.isBlank()) {
            SectionLabel("FAVORITES", accent = true)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            ) {
                items(favorites, key = { it.number }) { contact ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(64.dp).clickable { vm.call(contact.number) },
                    ) {
                        Avatar(contact.initials, size = 56, seed = contact.number.hashCode())
                        Spacer(Modifier.height(6.dp))
                        Text(
                            contact.name.substringBefore(' '),
                            fontSize = 12.sp, color = extras.textMuted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        SectionLabel("ALL CONTACTS · " + filtered.size)
        LazyColumn(Modifier.fillMaxSize()) {
            items(filtered, key = { it.number }) { contact -> ContactRow(contact) { vm.call(contact.number) } }
        }
    }
}

@Composable
private fun ContactRow(contact: Contact, onCall: () -> Unit) {
    val extras = LocalCallColors.current
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onCall).padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Avatar(contact.initials, seed = contact.number.hashCode())
        Spacer(Modifier.width(16.dp))
        Column {
            Text(contact.name, fontSize = 16.sp, color = scheme.onBackground)
            Text(contact.number, fontSize = 13.sp, color = extras.textMuted)
        }
    }
}
