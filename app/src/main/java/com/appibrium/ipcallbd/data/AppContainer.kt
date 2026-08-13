package com.appibrium.ipcallbd.data

import android.content.Context
import com.appibrium.ipcallbd.data.db.AppDatabase
import com.appibrium.ipcallbd.data.repo.AccountRepository
import com.appibrium.ipcallbd.data.repo.CallHistoryRepository
import com.appibrium.ipcallbd.data.repo.ContactsRepository
import com.appibrium.ipcallbd.data.repo.SettingsRepository
import com.appibrium.ipcallbd.sip.SipEngine

/** Manual DI. Swap for Hilt if the team prefers. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val db = AppDatabase.get(appContext)
    val accounts = AccountRepository(appContext)
    val settings = SettingsRepository(appContext)
    val callHistory = CallHistoryRepository(db.callLogDao())
    val contacts = ContactsRepository(appContext)
    val sip = SipEngine(appContext, callHistory)
}
