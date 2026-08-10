package com.appibrium.ipcallbd.telecom

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.annotation.RequiresApi

/** Registers IP CALL BD as a self-managed calling app with the system Telecom stack. */
object PhoneAccountRegistrar {

    private const val ACCOUNT_ID = "ipcallbd_sip"

    fun handle(context: Context) = PhoneAccountHandle(
        ComponentName(context, IpCallConnectionService::class.java), ACCOUNT_ID
    )

    @RequiresApi(Build.VERSION_CODES.O)
    fun register(context: Context) {
        val telecom = context.getSystemService(TelecomManager::class.java) ?: return
        val account = PhoneAccount.builder(handle(context), "IP CALL BD")
            .setAddress(Uri.fromParts("sip", "ipcallbd", null))
            .setCapabilities(PhoneAccount.CAPABILITY_SELF_MANAGED)
            .setSupportedUriSchemes(listOf("sip", "tel"))
            .setShortDescription("SIP calling")
            .build()
        runCatching { telecom.registerPhoneAccount(account) }
    }
}
