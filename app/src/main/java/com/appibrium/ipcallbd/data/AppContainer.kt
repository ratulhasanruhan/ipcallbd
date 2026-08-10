package com.appibrium.ipcallbd.data

import android.content.Context
import com.appibrium.ipcallbd.data.db.AppDatabase
import com.appibrium.ipcallbd.data.repo.AccountRepository
import com.appibrium.ipcallbd.data.repo.CallHistoryRepository
import com.appibrium.ipcallbd.data.repo.ContactsRepository
import com.appibrium.ipcallbd.sip.SipEngine

/** Manual DI. Swap for Hilt if the team prefers. */
class AppContainer(context: Context) {
    private val db = AppDatabase.get(context)
    val accounts = AccountRepository(context)
    val callHistory = CallHistoryRepository(db.callLogDao())
    val contacts = ContactsRepository(context)
    val sip = SipEngine(context, callHistory)
}
