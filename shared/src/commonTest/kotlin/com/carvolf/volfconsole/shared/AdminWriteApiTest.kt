package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.AdminAccessInput
import com.carvolf.volfconsole.shared.api.AdminSearch
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.auth.InMemorySessionStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** Console Users writes: path, method, body, and refusals. */
class AdminWriteApiTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val session = InMemorySessionStore().apply { saveToken("tok.sig") }
    private fun client(engine: MockEngine) = ApiClient(ApiConfig("https://console.example/"), session, engine)

    @Test
    fun accessIsPatchedWithRoleAreasAndConsoleRole() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Patch, request.method)
            assertEquals("/api/console/v1/admins/a1", request.url.encodedPath)
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            assertEquals("""{"role":"admin","areas":["garages","plans"],"platformRoleId":""}""", request.body.toByteArray().decodeToString())
            respond("""{"data":null,"message":"Admin updated."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Admin updated.", client(engine).updateAdminAccess("a1", AdminAccessInput("admin", listOf("garages", "plans"), "")))
    }

    @Test
    fun theLastSuperAdminCantBeDemoted() = runTest {
        val engine = MockEngine {
            respond("""{"error":{"code":"rejected","message":"At least one active Super Admin must remain. Make someone else a Super Admin first."}}""", HttpStatusCode.Conflict, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { client(engine).updateAdminAccess("a1", AdminAccessInput("admin", listOf("garages"), "")) }
        assertEquals(409, e.status)
    }

    @Test
    fun statusIsPostedToItsPath() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/console/v1/admins/a1/status", request.url.encodedPath)
            assertEquals("""{"status":"disabled"}""", request.body.toByteArray().decodeToString())
            respond("""{"data":null,"message":"Access disabled."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Access disabled.", client(engine).setAdminStatus("a1", "disabled"))
    }

    @Test
    fun aShortReasonComesBackOnTheReasonField() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/admins/a1/reset-two-factor", request.url.encodedPath)
            assertEquals("""{"reason":"lost"}""", request.body.toByteArray().decodeToString())
            respond("""{"error":{"code":"validation_failed","message":"Check the highlighted fields.","fieldErrors":{"reason":["Say why (5 to 500 characters)."]}}}""", HttpStatusCode.UnprocessableEntity, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { client(engine).resetAdminTwoFactor("a1", "lost") }
        assertEquals(listOf("Say why (5 to 500 characters)."), e.fieldErrors["reason"])
    }

    @Test
    fun consoleRolesAreRead() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/console/v1/admins/options", request.url.encodedPath)
            respond("""{"data":{"roles":[{"id":"r1","name":"Support","areas":["garages","approvals"]}]}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val role = client(engine).adminOptions().roles.single()
        assertEquals("Support", role.name)
        assertEquals(listOf("garages", "approvals"), role.areas)
    }

    @Test
    fun anOlderServersRowsLeaveTheNewFieldsAtTheirDefaults() = runTest {
        val engine = MockEngine {
            respond("""{"data":{"items":[{"id":"a1","name":"Asha","role":"admin","status":"active","createdAt":"2026-12-01T00:00:00.000Z"}],"total":1}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val row = client(engine).searchAdmins(AdminSearch()).items.single()
        assertNull(row.platformRoleId)
        assertFalse(row.twoFactorEnabled)
        assertFalse(row.isSelf)
    }
}
