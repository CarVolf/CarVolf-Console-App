package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.auth.AuthRepository
import com.carvolf.volfconsole.shared.auth.InMemorySessionStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthRepositoryTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private fun repository(session: InMemorySessionStore): AuthRepository {
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/me" -> respond(
                    """{"data":{"user":{"id":"u1","name":"Ravi","email":"r@x.in"},"role":"super_admin"}}""",
                    HttpStatusCode.OK, jsonHeaders,
                )
                "/api/v1/auth/sign-in" -> respond("""{"data":{"token":"new.sig","user":{"id":"u2","name":"B","email":"b@x.in"}}}""", HttpStatusCode.OK, jsonHeaders)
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
        assertEquals("super_admin", auth.current.value?.role)
    }

    @Test
    fun signOutAndForgetClearTheCurrentPerson() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val auth = repository(session)
        auth.me()
        auth.signOut()
        assertNull(auth.current.value)

        session.saveToken("t.s")
        auth.me()
        auth.forgetOnThisDevice()
        assertNull(auth.current.value)
    }

    @Test
    fun signInDropsThePreviousPerson() = runTest {
        val session = InMemorySessionStore().apply { saveToken("t.s") }
        val auth = repository(session)
        auth.me()
        auth.signIn("b@x.in", "pw")
        assertNull(auth.current.value)
        assertEquals("new.sig", session.token())
    }
}
