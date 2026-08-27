package com.appibrium.ipcallbd.data.repo

import com.appibrium.ipcallbd.data.network.LoginApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType

/**
 * Exercises [LoginRepository] against a real HTTP stack (MockWebServer) so the
 * Retrofit/OkHttp wiring and the error-body parsing are covered, not just the
 * mapping function in isolation. Scenarios mirror
 * docs/IPCall_BD_Login_API_Documentation.pdf section 3.4.
 */
class LoginRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: LoginRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        val json = Json { ignoreUnknownKeys = true }
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(LoginApi::class.java)

        repository = LoginRepository(api, bearerToken = "test-token", json = json)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `successful login returns the server issued identity`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {"status_code":200,"success":true,"message":"Login successful.",
                 "data":{"user":"1001","password":"mySecretPass","domain":"talk.ipcall.bd"}}
                """.trimIndent()
            )
        )

        val result = repository.login("1001", "mySecretPass")

        assertEquals(LoginResult.Success("1001", "mySecretPass", "talk.ipcall.bd"), result)
    }

    @Test
    fun `request carries the bearer token and json body`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"status_code":200,"success":true,"message":"ok","data":{"user":"1001","password":"p","domain":"d"}}"""
            )
        )

        repository.login("1001", "mySecretPass")

        val request: RecordedRequest = server.takeRequest()
        assertEquals("/api/login/", request.path)
        assertEquals("Bearer test-token", request.getHeader("Authorization"))
        assertTrue(request.body.readUtf8().contains("\"mySecretPass\""))
    }

    @Test
    fun `wrong credentials surface the server message`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"success": false, "message": "Invalid username or password."}"""
            )
        )

        val result = repository.login("1001", "wrongPass")

        assertEquals(LoginResult.Failure("Invalid username or password."), result)
    }

    @Test
    fun `invalid bearer token surfaces the server message`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"success": false, "message": "Invalid authorization token."}"""
            )
        )

        val result = repository.login("1001", "mySecretPass")

        assertEquals(LoginResult.Failure("Invalid authorization token."), result)
    }

    @Test
    fun `server error without a parseable body falls back to the status code`() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("Internal Server Error"))

        val result = repository.login("1001", "mySecretPass")

        assertEquals(LoginResult.Failure("Login failed (500)."), result)
    }

    @Test
    fun `unreachable server is reported as a connection problem`() = runTest {
        server.shutdown()

        val result = repository.login("1001", "mySecretPass")

        assertEquals(
            LoginResult.Failure("Could not reach the server. Check your connection."),
            result,
        )
    }
}
