package com.appibrium.ipcallbd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appibrium.ipcallbd.core.SipTransport
import com.appibrium.ipcallbd.sip.SipCapabilities
import com.appibrium.ipcallbd.ui.LoginState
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

    val loginState by vm.loginState.collectAsStateWithLifecycle()
    val submitting = loginState is LoginState.Submitting
    val error = (loginState as? LoginState.Failed)?.message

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
            onValueChange = { username = it; vm.dismissLoginError() },
            label = { Text("Username") },
            singleLine = true,
            enabled = !submitting,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; vm.dismissLoginError() },
            label = { Text("Password") },
            singleLine = true,
            enabled = !submitting,
            isError = error != null,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )

        Spacer(Modifier.height(16.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val options = listOf(SipTransport.UDP, SipTransport.WSS)
            options.forEachIndexed { index, option ->
                val supported = option != SipTransport.WSS || SipCapabilities.WSS_SUPPORTED
                SegmentedButton(
                    selected = transport == option,
                    onClick = { transport = option; vm.dismissLoginError() },
                    enabled = !submitting && supported,
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) { Text(option.name) }
            }
        }
        if (!SipCapabilities.WSS_SUPPORTED) {
            Spacer(Modifier.height(8.dp))
            Text(
                "WSS needs a SIP stack built with WebSocket support; this build has none.",
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (error != null) {
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(scheme.error.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.ErrorOutline, null, tint = scheme.error, modifier = Modifier.size(20.dp))
                Text(error, fontSize = 14.sp, color = scheme.error)
            }
        }

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = { vm.login(username.trim(), password, transport, onSignedIn) },
            enabled = username.isNotBlank() && password.isNotBlank() && !submitting,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
        ) {
            if (submitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = scheme.onPrimary,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(12.dp))
                Text("Registering…", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            } else {
                Text("Sign in", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(Modifier.weight(1f))
        Text("IP CALL BD · v1.0.0", fontSize = 12.sp, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
    }
}
