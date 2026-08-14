package com.appibrium.ipcallbd.data.repo

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.appibrium.ipcallbd.BuildConfig
import com.appibrium.ipcallbd.core.SipAccount
import com.appibrium.ipcallbd.core.SipTransport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sip_account")

/**
 * Stores the SIP account. Everything except the password lives in DataStore; the
 * password is held in [SecureCredentialStore], encrypted against the Android
 * Keystore.
 */
class AccountRepository(
    private val context: Context,
    private val credentials: SecureCredentialStore,
) {

    private val kUser = stringPreferencesKey("username")
    private val kDomain = stringPreferencesKey("domain")
    private val kTransport = stringPreferencesKey("transport")

    /** Where the password used to be kept, in the clear. Read only to migrate it. */
    private val kLegacyPass = stringPreferencesKey("password")

    val account: Flow<SipAccount?> = context.dataStore.data.map { prefs ->
        val user = prefs[kUser] ?: return@map null
        // The legacy fallback keeps an upgrading install signed in during the
        // window before migrateLegacyPassword has finished; without it the app
        // would briefly decide it was logged out and bounce to the login screen.
        val pass = credentials.password() ?: prefs[kLegacyPass] ?: return@map null
        SipAccount(
            username = user,
            password = pass,
            domain = prefs[kDomain] ?: BuildConfig.SIP_DOMAIN,
            transport = runCatching {
                SipTransport.valueOf(prefs[kTransport] ?: SipTransport.UDP.name)
            }.getOrDefault(SipTransport.UDP),
            port = BuildConfig.SIP_UDP_PORT,
            wsUrl = BuildConfig.SIP_WS_URL,
        )
    }

    suspend fun save(account: SipAccount) {
        credentials.setPassword(account.password)
        context.dataStore.edit { prefs ->
            prefs[kUser] = account.username
            prefs[kDomain] = account.domain
            prefs[kTransport] = account.transport.name
            prefs.remove(kLegacyPass)
        }
    }

    suspend fun clear() {
        credentials.clear()
        context.dataStore.edit { it.clear() }
    }

    /**
     * Moves a password written by an older build out of DataStore and into the
     * encrypted store. Runs once at startup; a no-op on a clean install.
     */
    suspend fun migrateLegacyPassword() {
        val legacy = context.dataStore.data.first()[kLegacyPass] ?: return
        credentials.setPassword(legacy)
        context.dataStore.edit { it.remove(kLegacyPass) }
    }

    /** Debug-build convenience so QA does not retype the test extension. */
    fun devPrefill(): SipAccount? {
        if (!BuildConfig.DEBUG || BuildConfig.DEV_USER.isBlank()) return null
        return SipAccount(
            username = BuildConfig.DEV_USER,
            password = BuildConfig.DEV_PASS,
            domain = BuildConfig.SIP_DOMAIN,
            transport = runCatching {
                SipTransport.valueOf(BuildConfig.DEV_TRANSPORT.uppercase())
            }.getOrDefault(SipTransport.UDP),
            port = BuildConfig.SIP_UDP_PORT,
            wsUrl = BuildConfig.SIP_WS_URL,
        )
    }
}
