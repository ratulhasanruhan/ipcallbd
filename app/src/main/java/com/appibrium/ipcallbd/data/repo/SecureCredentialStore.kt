package com.appibrium.ipcallbd.data.repo

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import java.io.IOException
import java.security.GeneralSecurityException

/**
 * Keystore-backed storage for the SIP password.
 *
 * The password used to sit in plain DataStore, readable by anyone with access to
 * the app's data directory (a rooted device, or a debuggable build via `run-as`).
 * It is the credential for a real PBX extension that can place billed calls, so
 * it is the one value here worth encrypting at rest.
 */
class SecureCredentialStore(private val context: Context) {

    private val prefs: SharedPreferences? by lazy { openOrRecreate() }

    fun password(): String? = prefs?.getString(KEY_PASSWORD, null)

    fun setPassword(value: String) {
        prefs?.edit()?.putString(KEY_PASSWORD, value)?.apply()
    }

    fun clear() {
        prefs?.edit()?.clear()?.apply()
    }

    private fun open(): SharedPreferences {
        val alias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        return EncryptedSharedPreferences.create(
            FILE_NAME,
            alias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    /**
     * The master key can become unusable without the app doing anything wrong —
     * a device-to-device restore copies the encrypted file but not the hardware
     * key, and some OEM keystores drop entries after an OS update. In that case
     * the stored password is unrecoverable, so the file is discarded and rebuilt:
     * the user has to sign in once more, which is a far better outcome than the
     * app throwing on every launch.
     */
    private fun openOrRecreate(): SharedPreferences? = try {
        open()
    } catch (e: GeneralSecurityException) {
        recreate(e)
    } catch (e: IOException) {
        recreate(e)
    }

    private fun recreate(cause: Exception): SharedPreferences? {
        Log.w(TAG, "Encrypted credential store unreadable; rebuilding it", cause)
        return try {
            context.deleteSharedPreferences(FILE_NAME)
            open()
        } catch (e: Exception) {
            // Never let credential storage take the process down. Returning null
            // degrades to "no saved password", which surfaces as a sign-in prompt.
            Log.e(TAG, "Could not rebuild the encrypted credential store", e)
            null
        }
    }

    private companion object {
        const val TAG = "SecureCredentialStore"
        const val FILE_NAME = "sip_credentials"
        const val KEY_PASSWORD = "password"
    }
}
