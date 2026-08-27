package com.appibrium.ipcallbd.data

import android.content.Context
import com.appibrium.ipcallbd.BuildConfig
import com.appibrium.ipcallbd.data.db.AppDatabase
import com.appibrium.ipcallbd.data.network.LoginApi
import com.appibrium.ipcallbd.data.repo.AccountRepository
import com.appibrium.ipcallbd.data.repo.CallHistoryRepository
import com.appibrium.ipcallbd.data.repo.ContactsRepository
import com.appibrium.ipcallbd.data.repo.LoginRepository
import com.appibrium.ipcallbd.data.repo.SecureCredentialStore
import com.appibrium.ipcallbd.data.repo.SettingsRepository
import com.appibrium.ipcallbd.sip.SipEngine
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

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

    private val loginJson = Json { ignoreUnknownKeys = true }
    private val loginHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    private val loginApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(loginHttpClient)
        .addConverterFactory(loginJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(LoginApi::class.java)
    val auth = LoginRepository(loginApi, BuildConfig.API_LOGIN_TOKEN)

    /** Lives as long as the process; only used for one-off startup maintenance. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // Lift a plaintext password written by an older build into the Keystore.
        scope.launch { runCatching { accounts.migrateLegacyPassword() } }
    }
}
