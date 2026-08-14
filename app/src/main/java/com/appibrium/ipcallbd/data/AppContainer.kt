package com.appibrium.ipcallbd.data

import android.content.Context
import com.appibrium.ipcallbd.data.db.AppDatabase
import com.appibrium.ipcallbd.data.repo.AccountRepository
import com.appibrium.ipcallbd.data.repo.CallHistoryRepository
import com.appibrium.ipcallbd.data.repo.ContactsRepository
import com.appibrium.ipcallbd.data.repo.SecureCredentialStore
import com.appibrium.ipcallbd.data.repo.SettingsRepository
import com.appibrium.ipcallbd.sip.SipEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual DI. Swap for Hilt if the team prefers. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    private val db = AppDatabase.get(appContext)
    private val credentials = SecureCredentialStore(appContext)

    val accounts = AccountRepository(appContext, credentials)
    val settings = SettingsRepository(appContext)
    val callHistory = CallHistoryRepository(db.callLogDao())
    val contacts = ContactsRepository(appContext)
    val sip = SipEngine(appContext, callHistory)

    /** Lives as long as the process; only used for one-off startup maintenance. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // Lift a plaintext password written by an older build into the Keystore.
        scope.launch { runCatching { accounts.migrateLegacyPassword() } }
    }
}
