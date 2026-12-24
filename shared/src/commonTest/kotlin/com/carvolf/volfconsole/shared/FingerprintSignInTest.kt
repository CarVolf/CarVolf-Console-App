package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.auth.AuthRepository
import com.carvolf.volfconsole.shared.auth.FingerprintKey
import com.carvolf.volfconsole.shared.auth.FingerprintResult
import com.carvolf.volfconsole.shared.auth.FingerprintSignIn
import com.carvolf.volfconsole.shared.auth.InMemorySessionStore
import com.carvolf.volfconsole.shared.auth.KeySignature
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FingerprintSignInTest {
    private class FakeKey(var owner: String? = null, var answer: KeySignature = KeySignature.Signed("sig")) : FingerprintKey {
        var pair: String? = owner?.let { "key1" }
        var made = 0
        var signed: String? = null
        override fun isAvailable() = true
        override fun email() = owner
        override fun publicKey() = pair
        override fun create(): String { owner = null; made++; return "new$made".also { pair = it } }
        override fun keepFor(email: String) { owner = email }
        override suspend fun sign(message: String): KeySignature { signed = message; return answer }
        override fun forget() { owner = null; pair = null }
    }

    private val session = InMemorySessionStore()
    private val requests = mutableListOf<Pair<String, String>>()
    private val refused = HttpStatusCode.Unauthorized to """{"error":{"code":"fingerprint_refused","message":"Ended."}}"""

    private fun phone(key: FakeKey, answers: Map<String, Pair<HttpStatusCode, String>> = emptyMap()): Pair<FingerprintSignIn, AuthRepository> {
        val engine = MockEngine { request ->
            val path = request.url.encodedPath.removePrefix("/api/console/v1/auth/")
            requests += path to request.body.toByteArray().decodeToString()
            val (status, body) = answers[path] ?: (HttpStatusCode.OK to when (path) {
                "fingerprint/challenge" -> """{"data":{"challenge":"c1"}}"""
                "fingerprint/sign-in" -> """{"data":{"token":"new.sig","user":{"id":"u1","name":"Asha Rao","email":"asha@carvolf.in"}}}"""
                else -> """{"data":null,"message":"Done."}"""
            })
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val api = ApiClient(ApiConfig("https://console.example"), session, engine)
        val auth = AuthRepository(api, session)
        return FingerprintSignIn(api, auth, key) to auth
    }

    @Test
    fun aSignedChallengeStartsANewSessionWithoutAPassword() = runTest {
        val key = FakeKey("asha@carvolf.in")
        val (fingerprint, _) = phone(key)
        assertTrue(fingerprint.ready.value)
        assertEquals(FingerprintResult.SignedIn, fingerprint.signIn())
        assertEquals("carvolf-console-fingerprint-v1:c1", key.signed)
        assertEquals("""{"publicKey":"key1","challenge":"c1","signature":"sig"}""", requests.last().second)
        assertEquals("new.sig", session.token())
        assertEquals("asha@carvolf.in", session.lastEmail())
    }

    @Test
    fun aKeyTheServerRefusesIsForgottenAndThePasswordIsNeeded() = runTest {
        val key = FakeKey("asha@carvolf.in")
        val (fingerprint, _) = phone(key, mapOf("fingerprint/challenge" to refused))
        assertEquals(FingerprintResult.PasswordNeeded, fingerprint.signIn())
        assertNull(key.publicKey())
        assertNull(key.signed) // no pointless prompt
        assertFalse(fingerprint.ready.value)
        assertTrue(fingerprint.justEnded.value)
        assertFalse(session.signedIn.value)
    }

    @Test
    fun aLateSignatureKeepsTheKey() = runTest {
        val key = FakeKey("asha@carvolf.in")
        val (fingerprint, _) = phone(key, mapOf("fingerprint/sign-in" to refused))
        assertIs<FingerprintResult.Failed>(fingerprint.signIn())
        assertEquals("key1", key.publicKey())
        assertTrue(fingerprint.ready.value)
    }

    @Test
    fun aSignInTooOldToEnrolKeepsTheSession() = runTest {
        session.saveToken("t.s")
        val old = HttpStatusCode.Forbidden to """{"error":{"code":"recent_sign_in_required","message":"Sign in again."}}"""
        val key = FakeKey()
        val (fingerprint, _) = phone(key, mapOf("fingerprint" to old))
        fingerprint.enrol("asha@carvolf.in")
        assertNull(key.publicKey())
        assertFalse(fingerprint.ready.value)
        assertEquals("t.s", session.token())
    }

    @Test
    fun aKeyThePhoneLostNeedsThePassword() = runTest {
        val (fingerprint, _) = phone(FakeKey("asha@carvolf.in", KeySignature.Gone))
        assertEquals(FingerprintResult.PasswordNeeded, fingerprint.signIn())
        assertFalse(fingerprint.ready.value)
    }

    @Test
    fun closingThePromptOrAServerErrorKeepsTheKey() = runTest {
        val cancelled = FakeKey("asha@carvolf.in", KeySignature.Cancelled)
        assertEquals(FingerprintResult.Cancelled, phone(cancelled).first.signIn())
        assertEquals("key1", cancelled.publicKey())

        val key = FakeKey("asha@carvolf.in")
        val busy = HttpStatusCode.TooManyRequests to """{"error":{"code":"rate_limited","message":"Wait a minute."}}"""
        val (fingerprint, _) = phone(key, mapOf("fingerprint/challenge" to busy))
        assertIs<FingerprintResult.Failed>(fingerprint.signIn())
        assertTrue(fingerprint.ready.value)
    }

    @Test
    fun enrollingIsOncePerAccountAndAFailureLeavesNoKey() = runTest {
        session.saveToken("t.s")
        val key = FakeKey()
        val (fingerprint, _) = phone(key)
        fingerprint.enrol("asha@carvolf.in")
        fingerprint.enrol("Asha@carvolf.in")
        assertEquals(1, key.made)
        assertTrue(fingerprint.ready.value)
        // Someone else signs in on this phone: the key becomes theirs.
        fingerprint.enrol("imran@carvolf.in")
        assertEquals("imran@carvolf.in", key.owner)

        // A server that doesn't have fingerprint sign-in yet.
        val other = FakeKey()
        val (older, _) = phone(other, mapOf("fingerprint" to (HttpStatusCode.NotFound to "<html>")))
        older.enrol("asha@carvolf.in")
        assertNull(other.publicKey())
        assertFalse(older.ready.value)
        assertTrue(session.signedIn.value)
    }

    @Test
    fun turningItOffForgetsTheKeyHereAndOnTheServer() = runTest {
        session.saveToken("t.s")
        val key = FakeKey("asha@carvolf.in")
        val (fingerprint, _) = phone(key)
        fingerprint.turnOff()
        assertEquals("fingerprint/forget" to """{"publicKey":"key1"}""", requests.last())
        assertNull(key.publicKey())
        assertFalse(fingerprint.ready.value)
    }

    @Test
    fun signingOutOnPurposeIsRememberedUntilTheNextSignIn() = runTest {
        session.saveToken("t.s")
        val (fingerprint, auth) = phone(FakeKey("asha@carvolf.in"))
        assertFalse(auth.leftOnPurpose)
        auth.signOut()
        assertTrue(auth.leftOnPurpose)
        assertTrue(fingerprint.ready.value)
        fingerprint.signIn()
        assertFalse(auth.leftOnPurpose)
    }
}
