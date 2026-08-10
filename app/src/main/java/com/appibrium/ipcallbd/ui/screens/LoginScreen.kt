package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.core.SipTransport
import com.appibrium.ipcallbd.ui.MainViewModel

/** Screen 1 — sign in. Server domain and transport come from BuildConfig, per design. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(vm: MainViewModel, onSignedIn: () -> Unit) {
    val prefill = remember { vm.devPrefill() }
    var username by rememberSaveable { mutableStateOf(prefill?.username ?: "") }
    var password by rememberSaveable { mutableStateOf(prefill?.password ?: "") }
    var transport by rememberSaveable { mutableStateOf(prefill?.transport ?: SipTransport.UDP) }
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1.1f))

        Box(
            Modifier.size(64.dp).background(scheme.primary, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Call, null, tint = scheme.onPrimary, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("IP CALL BD", fontSize = 30.sp, fontWeight = FontWeight.Medium, color = scheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text("Sign in to your account", fontSize = 15.sp, color = scheme.onSurfaceVariant)

        Spacer(Modifier.height(36.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )

        Spacer(Modifier.height(16.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val options = listOf(SipTransport.UDP, SipTransport.WSS)
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = transport == option,
                    onClick = { transport = option },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) { Text(option.name) }
            }
        }

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                vm.login(username.trim(), password, transport)
                onSignedIn()
            },
            enabled = username.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
        ) { Text("Sign in", fontSize = 16.sp, fontWeight = FontWeight.Medium) }

        Spacer(Modifier.weight(1f))
        Text("IP CALL BD · v1.0.0", fontSize = 12.sp, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
    }
}
