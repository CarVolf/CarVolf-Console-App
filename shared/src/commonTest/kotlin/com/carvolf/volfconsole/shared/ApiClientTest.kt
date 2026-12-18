package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.CodeMethod
import com.carvolf.volfconsole.shared.api.GarageSearch
import com.carvolf.volfconsole.shared.auth.InMemorySessionStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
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
    private fun client(session: InMemorySessionStore, engine: MockEngine, bypass: String = "") =
        ApiClient(ApiConfig("https://console.example/", vercelBypass = bypass), session, engine)

    @Test
    fun passwordStepReturnsAChallengeAndSendsNoBearer() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/auth/sign-in", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
            assertEquals("""{"email":"asha@carvolf.in","password":"pw"}""", request.body.toByteArray().decodeToString())
            respond(
                """{"data":{"twoFactorRequired":true,"challenge":"abc.sig","challengeExpiresAt":"2026-12-08T10:10:00Z","methods":["totp","backup_code"]}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val step = client(InMemorySessionStore(), engine).passwordStep("asha@carvolf.in", "pw")
        assertEquals("abc.sig", step.challenge)
        assertEquals(listOf("totp", "backup_code"), step.methods)
        // Printing it never shows the challenge.
        assertFalse("abc.sig" in step.toString())
    }

    @Test
    fun codeStepSendsTheChallengeToTheRightPath() = runTest {
        val paths = mutableListOf<String>()
        val engine = MockEngine { request ->
            paths += request.url.encodedPath
            assertEquals("""{"challenge":"abc.sig","code":"123456"}""", request.body.toByteArray().decodeToString())
            respond("""{"data":{"token":"tok.sig","expiresAt":"2026-12-08T10:30:00Z","absoluteExpiresAt":"2026-12-08T22:00:00Z","user":{"id":"u1","name":"Asha Rao","email":"asha@carvolf.in"}}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val api = client(InMemorySessionStore(), engine)
        assertEquals("tok.sig", api.codeStep(CodeMethod.Authenticator, "abc.sig", "123456").token)
        api.codeStep(CodeMethod.BackupCode, "abc.sig", "123456")
        assertEquals(listOf("/api/console/v1/auth/two-factor/totp", "/api/console/v1/auth/two-factor/backup-code"), paths)
    }

    @Test
    fun aTrustedPhoneSendsItsDeviceTokenAndCanBeSignedInStraightAway() = runTest {
        val engine = MockEngine { request ->
            assertEquals("""{"email":"asha@carvolf.in","password":"pw","deviceToken":"dev1.sig"}""", request.body.toByteArray().decodeToString())
            respond(
                """{"data":{"twoFactorRequired":false,"token":"tok.sig","expiresAt":"2026-12-08T10:30:00Z","user":{"id":"u1","name":"Asha Rao","email":"asha@carvolf.in"},"deviceToken":"dev2.sig","deviceTrustedUntil":"2027-01-07T10:00:00Z"}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val step = client(InMemorySessionStore(), engine).passwordStep("asha@carvolf.in", "pw", deviceToken = "dev1.sig")
        assertFalse(step.twoFactorRequired)
        assertNull(step.challenge)
        assertEquals("tok.sig", step.token)
        assertEquals("dev2.sig", step.deviceToken)
        // Printing it never shows either token.
        assertFalse("tok.sig" in step.toString() || "dev2.sig" in step.toString())
    }

    @Test
    fun trustDeviceIsSentWithAnAuthenticatorCodeOnly() = runTest {
        val bodies = mutableListOf<String>()
        val engine = MockEngine { request ->
            bodies += request.body.toByteArray().decodeToString()
            respond("""{"data":{"token":"tok.sig","user":{"id":"u1","name":"Asha Rao","email":"asha@carvolf.in"},"deviceToken":"dev.sig"}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val api = client(InMemorySessionStore(), engine)
        val signedIn = api.codeStep(CodeMethod.Authenticator, "abc.sig", "123456", trustDevice = true)
        assertEquals("dev.sig", signedIn.deviceToken)
        assertFalse("dev.sig" in signedIn.toString())
        api.codeStep(CodeMethod.BackupCode, "abc.sig", "AbCdE-fGhIj", trustDevice = true)
        assertEquals(
            listOf("""{"challenge":"abc.sig","code":"123456","trustDevice":true}""", """{"challenge":"abc.sig","code":"AbCdE-fGhIj"}"""),
            bodies,
        )
    }

    @Test
    fun meReadsRoleAndAreasWithTheToken() = runTest {
        val session = InMemorySessionStore().apply { saveToken("tok.sig") }
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/me", request.url.encodedPath)
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            assertNull(request.headers["x-vercel-protection-bypass"])
            respond(
                """{"data":{"user":{"id":"u1","name":"Asha Rao","email":"asha@carvolf.in"},"platform":{"role":"admin","areas":["garages","plans"]},"session":{"expiresAt":"2026-12-08T10:30:00Z","absoluteExpiresAt":"2026-12-08T22:00:00Z"}}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val me = client(session, engine).me()
        assertEquals("Asha Rao", me.user.name)
        assertEquals(listOf("garages", "plans"), me.platform.areas)
        assertFalse(me.platform.superAdmin)
        assertEquals("2026-12-08T22:00:00Z", me.session?.absoluteExpiresAt)
    }

    @Test
    fun garageSearchSendsTheQueryInTheBody() = runTest {
        val session = InMemorySessionStore().apply { saveToken("tok.sig") }
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/garages/search", request.url.encodedPath)
            assertEquals("", request.url.encodedQuery)
            assertEquals("""{"q":"pune","status":"active","withSummary":true}""", request.body.toByteArray().decodeToString())
            respond(
                """{"data":{"items":[{"id":"g1","name":"Shree Auto Works","code":"CVG014","status":"active","city":"Pune","vehicles":1204,"createdAt":"2026-11-02T05:00:00Z"}],"page":1,"limit":25,"total":1,"stats":{"total":1,"active":1,"pending":0,"inactive":0,"archived":0},"filters":{"plans":[],"cities":[]}}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val page = client(session, engine).searchGarages(GarageSearch(query = "pune", status = "active", withSummary = true))
        assertEquals("CVG014", page.items.single().code)
        assertEquals(1, page.stats?.active)
    }

    @Test
    fun mapsTheErrorEnvelopeAndRetryAfter() = runTest {
        val engine = MockEngine {
            respond(
                """{"error":{"code":"mfa_locked","message":"Too many wrong codes."}}""",
                HttpStatusCode.TooManyRequests,
                headersOf(HttpHeaders.ContentType to listOf("application/json"), HttpHeaders.RetryAfter to listOf("900")),
            )
        }
        val e = assertFailsWith<ApiException> { client(InMemorySessionStore(), engine).codeStep(CodeMethod.Authenticator, "c", "000000") }
        assertEquals(ApiException.MFA_LOCKED, e.code)
        assertEquals(900, e.retryAfterSeconds)
    }

    @Test
    fun fieldErrorsComeThrough() = runTest {
        val engine = MockEngine {
            respond("""{"error":{"code":"validation_failed","message":"Check the highlighted fields.","fieldErrors":{"email":["Enter your email address."]}}}""", HttpStatusCode.UnprocessableEntity, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { client(InMemorySessionStore(), engine).passwordStep("", "") }
        assertEquals(listOf("Enter your email address."), e.fieldErrors["email"])
    }

    @Test
    fun unauthorizedClearsTheSession() = runTest {
        val session = InMemorySessionStore().apply { saveToken("old.sig") }
        val engine = MockEngine { respond("""{"error":{"code":"unauthenticated","message":"Sign in again."}}""", HttpStatusCode.Unauthorized, jsonHeaders) }
        assertFailsWith<ApiException> { client(session, engine).me() }
        assertFalse(session.signedIn.value)
        assertNull(session.token())
    }

    @Test
    fun aWrongCodeDoesNotTouchAStoredSession() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val engine = MockEngine { respond("""{"error":{"code":"invalid_code","message":"That code didn't work."}}""", HttpStatusCode.Unauthorized, jsonHeaders) }
        val e = assertFailsWith<ApiException> { client(session, engine).codeStep(CodeMethod.Authenticator, "c", "111111") }
        assertEquals(ApiException.INVALID_CODE, e.code)
        assertTrue(session.signedIn.value)
    }

    @Test
    fun aRedirectMeansTheServerHasNoConsoleApi() = runTest {
        // A console without the API sends its paths to the web sign-in page.
        val engine = MockEngine { respond("", HttpStatusCode.TemporaryRedirect, headersOf(HttpHeaders.Location, "/login")) }
        val e = assertFailsWith<ApiException> { client(InMemorySessionStore(), engine).passwordStep("a@b.in", "pw") }
        assertEquals(ApiException.NOT_CONNECTED, e.code)
    }

    @Test
    fun switchedOffIsNotReportedAsAWrongPassword() = runTest {
        // CONSOLE_API_ENABLED off: every route answers 404.
        val engine = MockEngine { respond("""{"error":{"code":"not_found","message":"Not found."}}""", HttpStatusCode.NotFound, jsonHeaders) }
        val e = assertFailsWith<ApiException> { client(InMemorySessionStore(), engine).passwordStep("a@b.in", "pw") }
        assertEquals(ApiException.NOT_CONNECTED, e.code)
    }

    @Test
    fun aWebPageIsNotConnectedAndKeepsTheSession() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val engine = MockEngine { respond("<html>Sign in</html>", HttpStatusCode.OK) }
        val e = assertFailsWith<ApiException> { client(session, engine).me() }
        assertEquals(ApiException.NOT_CONNECTED, e.code)
        assertTrue(session.signedIn.value)
    }

    @Test
    fun anUnknownGarageIsNotFound() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val engine = MockEngine { respond("""{"error":{"code":"not_found","message":"That garage doesn't exist or has been archived."}}""", HttpStatusCode.NotFound, jsonHeaders) }
        val e = assertFailsWith<ApiException> { client(session, engine).garage("0190a3f0-0000-7000-8000-000000000001") }
        assertEquals(ApiException.NOT_FOUND, e.code)
    }

    @Test
    fun noConnectionBecomesANetworkError() = runTest {
        val engine = MockEngine { throw IllegalStateException("offline") }
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val e = assertFailsWith<ApiException> { client(session, engine).me() }
        assertEquals(ApiException.NETWORK, e.code)
        assertTrue(session.signedIn.value)
    }
}
