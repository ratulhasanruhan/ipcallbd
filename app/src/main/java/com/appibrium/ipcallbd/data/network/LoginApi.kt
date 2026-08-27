package com.appibrium.ipcallbd.data.network

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@Serializable
data class LoginRequest(
    val user: String,
    val password: String,
)

@Serializable
data class LoginData(
    val user: String,
    val password: String,
    val domain: String,
)

@Serializable
data class LoginResponse(
    val status_code: Int = 0,
    val success: Boolean = false,
    val message: String = "",
    val data: LoginData? = null,
)

/** docs/IPCall_BD_Login_API_Documentation.pdf */
interface LoginApi {
    @POST("api/login/")
    suspend fun login(
        @Header("Authorization") token: String,
        @Body request: LoginRequest,
    ): Response<LoginResponse>
}
