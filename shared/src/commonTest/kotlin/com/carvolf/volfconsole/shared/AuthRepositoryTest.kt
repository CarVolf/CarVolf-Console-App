package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.CodeMethod
import com.carvolf.volfconsole.shared.auth.AuthRepository
import com.carvolf.volfconsole.shared.auth.InMemorySessionStore
import com.carvolf.volfconsole.shared.auth.SignInStart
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

class AuthRepositoryTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private val challengeAnswer = """{"data":{"twoFactorRequired":true,"challenge":"ch.sig","methods":["totp","backup_code"]}}"""
    private val totpAnswer = """{"data":{"token":"new.sig","user":{"id":"u2","name":"Imran","email":"imran@carvolf.in"}}}"""

    private fun repository(
        session: InMemorySessionStore,
        wrongCode: Boolean = false,
        signInAnswer: String = challengeAnswer,
        totp: String = totpAnswer,
    ): AuthRepository {
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/console/v1/me" -> respond(
                    """{"data":{"user":{"id":"u1","name":"Asha Rao","email":"asha@carvolf.in"},"platform":{"role":"super_admin","areas":["garages"]}}}""",
                    HttpStatusCode.OK, jsonHeaders,
                )
                "/api/console/v1/auth/sign-in" -> respond(signInAnswer, HttpStatusCode.OK, jsonHeaders)
                "/api/console/v1/auth/two-factor/totp" ->
                    if (wrongCode) respond("""{"error":{"code":"invalid_code","message":"That code didn't work."}}""", HttpStatusCode.Unauthorized, jsonHeaders)
                    else respond(totp, HttpStatusCode.OK, jsonHeaders)
                else -> respond("""{"data":null}""", HttpStatusCode.OK, jsonHeaders)
            }
        }
        return AuthRepository(ApiClient(ApiConfig("https://console.example"), session, engine), session)
    }

    @Test
    fun meKeepsTheCurrentAdmin() = runTest {
        val auth = repository(InMemorySessionStore().apply { saveToken("t.s") })
        assertNull(auth.current.value)
        auth.me()
        assertEquals("super_admin", auth.current.value?.platform?.role)
    }

    @Test
    fun thePasswordAloneSignsNobodyIn() = runTest {
        val session = InMemorySessionStore()
        val step = repository(session).startSignIn(" asha@carvolf.in ", "pw")
        assertEquals(SignInStart.CodeNeeded("ch.sig", deviceRefused = false), step)
        assertFalse(session.signedIn.value)
    }

    @Test
    fun aTrustedPhoneIsSignedInWithoutACodeAndGetsTheRenewedToken() = runTest {
        val session = InMemorySessionStore().apply { saveToken("old.sig") }
        val trusted = """{"data":{"twoFactorRequired":false,"token":"new.sig","user":{"id":"u1","name":"Asha Rao","email":"asha@carvolf.in"},"deviceToken":"dev2.sig"}}"""
        val step = repository(session, signInAnswer = trusted).startSignIn("asha@carvolf.in", "pw", deviceToken = "dev1.sig")
        assertEquals(SignInStart.SignedIn("dev2.sig"), step)
        assertEquals("new.sig", session.token())
        assertFalse("dev2.sig" in step.toString())
    }

    @Test
    fun aDeviceTokenAnsweredWithAChallengeWasRefused() = runTest {
        val step = repository(InMemorySessionStore()).startSignIn("asha@carvolf.in", "pw", deviceToken = "dev1.sig")
        assertEquals(SignInStart.CodeNeeded("ch.sig", deviceRefused = true), step)
    }

    @Test
    fun theCodeReturnsADeviceTokenOnlyWhenTrustWasAskedForAndGiven() = runTest {
        val withDevice = """{"data":{"token":"new.sig","user":{"id":"u2","name":"Imran","email":"imran@carvolf.in"},"deviceToken":"dev.sig"}}"""
        assertEquals("dev.sig", repository(InMemorySessionStore(), totp = withDevice).completeSignIn("ch.sig", CodeMethod.Authenticator, "123456", trustDevice = true))
        assertNull(repository(InMemorySessionStore(), totp = withDevice).completeSignIn("ch.sig", CodeMethod.Authenticator, "123456"))
        // A server without trusted devices signs in all the same, with nothing to keep.
        val session = InMemorySessionStore()
        assertNull(repository(session).completeSignIn("ch.sig", CodeMethod.Authenticator, "123456", trustDevice = true))
        assertTrue(session.signedIn.value)
    }

    @Test
    fun theEmailIsRememberedOnlyOnceThePasswordIsAcceptedAndOutlivesSignOut() = runTest {
        val session = InMemorySessionStore()
        val auth = repository(session)
        assertNull(auth.lastEmail)
        auth.startSignIn(" asha@carvolf.in ", "pw")
        assertEquals("asha@carvolf.in", auth.lastEmail)
        auth.signOut()
        assertEquals("asha@carvolf.in", auth.lastEmail)
    }

    @Test
    fun theCodeStoresTheNewSessionAndDropsThePreviousPerson() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val auth = repository(session)
        auth.me()
        auth.completeSignIn("ch.sig", CodeMethod.Authenticator, " 123456 ")
        assertNull(auth.current.value)
        assertEquals("new.sig", session.token())
    }

    @Test
    fun aWrongCodeStoresNothing() = runTest {
        val session = InMemorySessionStore()
        assertFailsWith<ApiException> { repository(session, wrongCode = true).completeSignIn("ch.sig", CodeMethod.Authenticator, "000000") }
        assertFalse(session.signedIn.value)
    }

    @Test
    fun signOutAndForgetClearTheCurrentPerson() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val auth = repository(session)
        auth.me()
        auth.signOut()
        assertNull(auth.current.value)
        assertFalse(session.signedIn.value)

        session.saveToken("t.s")
        auth.me()
        auth.forgetOnThisDevice()
        assertNull(auth.current.value)
        assertTrue(!session.signedIn.value)
    }
}
