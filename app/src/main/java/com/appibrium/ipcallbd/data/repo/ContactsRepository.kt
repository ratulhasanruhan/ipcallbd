package com.appibrium.ipcallbd.data.repo

import android.content.Context
import android.provider.ContactsContract
import com.appibrium.ipcallbd.core.Contact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContactsRepository(private val context: Context) {

    /** Reads device contacts. Caller must hold READ_CONTACTS. */
    suspend fun load(): List<Contact> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, Contact>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.STARRED,
        )
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection, null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                val number = c.getString(1) ?: continue
                out.putIfAbsent(number, Contact(name = name, number = number, favorite = c.getInt(2) == 1))
            }
        }
        out.values.toList()
    }
}
