package com.appibrium.ipcallbd.data.repo

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.appibrium.ipcallbd.BuildConfig
import com.appibrium.ipcallbd.core.SipAccount
import com.appibrium.ipcallbd.core.SipTransport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sip_account")

/**
 * Stores the SIP account. Move credentials to EncryptedSharedPreferences or the
 * Android Keystore before release — see README "Security".
 */
class AccountRepository(private val context: Context) {

    private val kUser = stringPreferencesKey("username")
    private val kPass = stringPreferencesKey("password")
    private val kDomain = stringPreferencesKey("domain")
    private val kTransport = stringPreferencesKey("transport")

    val account: Flow<SipAccount?> = context.dataStore.data.map { prefs ->
        val user = prefs[kUser] ?: return@map null
        val pass = prefs[kPass] ?: return@map null
        SipAccount(
            username = user,
            password = pass,
            domain = prefs[kDomain] ?: BuildConfig.SIP_DOMAIN,
            transport = SipTransport.valueOf(prefs[kTransport] ?: SipTransport.UDP.name),
            port = BuildConfig.SIP_UDP_PORT,
            wsUrl = BuildConfig.SIP_WS_URL,
        )
    }

    suspend fun save(account: SipAccount) {
        context.dataStore.edit { prefs ->
            prefs[kUser] = account.username
            prefs[kPass] = account.password
            prefs[kDomain] = account.domain
            prefs[kTransport] = account.transport.name
        }
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }

    /** Debug-build convenience so QA does not retype the test extension. */
    fun devPrefill(): SipAccount? {
        if (!BuildConfig.DEBUG || BuildConfig.DEV_USER.isBlank()) return null
        return SipAccount(
            username = BuildConfig.DEV_USER,
            password = BuildConfig.DEV_PASS,
            domain = BuildConfig.SIP_DOMAIN,
            transport = SipTransport.valueOf(BuildConfig.DEV_TRANSPORT.uppercase()),
            port = BuildConfig.SIP_UDP_PORT,
            wsUrl = BuildConfig.SIP_WS_URL,
        )
    }
}
