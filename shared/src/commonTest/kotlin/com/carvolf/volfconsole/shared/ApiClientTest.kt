package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.auth.InMemorySessionStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApiClientTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun sendsOnlyTheTokenAndReadsMe() = runTest {
        val session = InMemorySessionStore().apply { saveToken("tok.sig") }
        val engine = MockEngine { request ->
            assertEquals("/api/v1/me", request.url.encodedPath)
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            assertNull(request.headers["X-CarVolf-Garage"])
            assertNull(request.headers["x-vercel-protection-bypass"])
            respond(
                """{"data":{"user":{"id":"u1","name":"Ravi Kumar","email":"ravi@example.in"},"role":"super_admin"}}""",
                HttpStatusCode.OK,
                jsonHeaders,
            )
        }
        val me = ApiClient(ApiConfig("https://console.example"), session, engine).me()
        assertEquals("Ravi Kumar", me.user.name)
        assertEquals("super_admin", me.role)
    }

    @Test
    fun signInReturnsTheTokenAndSendsNoBearer() = runTest {
        val engine = MockEngine { request ->
            assertNull(request.headers[HttpHeaders.Authorization])
            assertEquals("secret", request.headers["x-vercel-protection-bypass"])
            respond("""{"data":{"token":"t.s","expiresAt":null,"user":{"id":"u1","name":"A","email":"a@b.in"}}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val result = ApiClient(ApiConfig("https://console.example/", vercelBypass = "secret"), InMemorySessionStore(), engine).signIn("a@b.in", "pw")
        assertEquals("t.s", result.token)
    }

    @Test
    fun mapsTheErrorEnvelope() = runTest {
        val engine = MockEngine {
            respond("""{"error":{"code":"validation_failed","message":"Check the highlighted fields.","fieldErrors":{"email":["Enter an email."]}}}""", HttpStatusCode.UnprocessableEntity, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { ApiClient(ApiConfig("https://console.example"), InMemorySessionStore(), engine).signIn("", "") }
        assertEquals(422, e.status)
        assertEquals("validation_failed", e.code)
        assertEquals(listOf("Enter an email."), e.fieldErrors["email"])
    }

    @Test
    fun unauthorizedClearsTheSession() = runTest {
        val session = InMemorySessionStore().apply { saveToken("old.sig") }
        val engine = MockEngine { respond("""{"error":{"code":"unauthorized","message":"Sign in again."}}""", HttpStatusCode.Unauthorized, jsonHeaders) }
        assertFailsWith<ApiException> { ApiClient(ApiConfig("https://console.example"), session, engine).me() }
        assertFalse(session.signedIn.value)
        assertNull(session.token())
    }

    @Test
    fun nonApiAnswerBecomesAReadableError() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val engine = MockEngine { respond("<html>Protected deployment</html>", HttpStatusCode.Forbidden) }
        val e = assertFailsWith<ApiException> { ApiClient(ApiConfig("https://console.example"), session, engine).me() }
        assertEquals(ApiException.UNEXPECTED, e.code)
        assertTrue(session.signedIn.value)
    }

    @Test
    fun wrongPasswordShowsTheServerMessageAndKeepsNoSession() = runTest {
        val engine = MockEngine {
            respond("""{"error":{"code":"invalid_credentials","message":"Email or password is wrong."}}""", HttpStatusCode.Unauthorized, jsonHeaders)
        }
        val session = InMemorySessionStore()
        val e = assertFailsWith<ApiException> { ApiClient(ApiConfig("https://console.example"), session, engine).signIn("a@b.in", "bad") }
        assertEquals("invalid_credentials", e.code)
        assertEquals("Email or password is wrong.", e.message)
        assertFalse(session.signedIn.value)
    }

    @Test
    fun apiSwitchedOffIsNotReportedAsAWrongPassword() = runTest {
        // MOBILE_API_ENABLED off: every /api/v1 route answers 404.
        val engine = MockEngine { respond("""{"error":{"code":"not_found","message":"Not found."}}""", HttpStatusCode.NotFound, jsonHeaders) }
        val e = assertFailsWith<ApiException> { ApiClient(ApiConfig("https://console.example"), InMemorySessionStore(), engine).signIn("a@b.in", "pw") }
        assertEquals(404, e.status)
        assertEquals("not_found", e.code)
    }

    @Test
    fun noConnectionBecomesANetworkError() = runTest {
        val engine = MockEngine { throw IllegalStateException("offline") }
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val e = assertFailsWith<ApiException> { ApiClient(ApiConfig("https://console.example"), session, engine).me() }
        assertEquals(ApiException.NETWORK, e.code)
        assertTrue(session.signedIn.value)
    }
}
