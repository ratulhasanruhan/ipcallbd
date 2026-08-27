package com.appibrium.ipcallbd.data.repo

import com.appibrium.ipcallbd.data.network.LoginApi
import com.appibrium.ipcallbd.data.network.LoginRequest
import com.appibrium.ipcallbd.data.network.LoginResponse
import java.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Response

/** Outcome of a call to the IPCall BD login API. */
sealed interface LoginResult {
    /** Server-validated SIP identity to register with — not necessarily what was typed. */
    data class Success(val user: String, val password: String, val domain: String) : LoginResult
    data class Failure(val message: String) : LoginResult
}

/**
 * Talks to POST /api/login/ (docs/IPCall_BD_Login_API_Documentation.pdf) to verify
 * credentials before the app attempts a SIP REGISTER with them.
 */
class LoginRepository(
    private val api: LoginApi,
    private val bearerToken: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun login(user: String, password: String): LoginResult {
        val response = try {
            api.login("Bearer $bearerToken", LoginRequest(user, password))
        } catch (e: IOException) {
            return LoginResult.Failure("Could not reach the server. Check your connection.")
        } catch (e: SerializationException) {
            return LoginResult.Failure("Unexpected response from the server.")
        }
        return toResult(response)
    }

    private fun toResult(response: Response<LoginResponse>): LoginResult {
        val body = response.body()
        if (response.isSuccessful && body?.success == true && body.data != null) {
            return LoginResult.Success(body.data.user, body.data.password, body.data.domain)
        }
        val message = body?.message?.takeIf { it.isNotBlank() }
            ?: errorMessage(response)
        return LoginResult.Failure(message ?: "Login failed (${response.code()}).")
    }

    private fun errorMessage(response: Response<LoginResponse>): String? {
        val raw = response.errorBody()?.string() ?: return null
        return runCatching { json.decodeFromString<LoginResponse>(raw).message }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }
}
