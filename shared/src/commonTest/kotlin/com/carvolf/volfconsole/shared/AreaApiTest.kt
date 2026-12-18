package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.AdminSearch
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.ApprovalSearch
import com.carvolf.volfconsole.shared.api.FeatureGroup
import com.carvolf.volfconsole.shared.api.FeatureModule
import com.carvolf.volfconsole.shared.api.MasterSearch
import com.carvolf.volfconsole.shared.api.SubscriptionSearch
import com.carvolf.volfconsole.shared.api.featureGroups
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The console areas' read calls: paths, bodies (search text never in a URL), the token, and decoding. */
class AreaApiTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val session = InMemorySessionStore().apply { saveToken("tok.sig") }
    private fun client(engine: MockEngine) = ApiClient(ApiConfig("https://console.example/"), session, engine)

    @Test
    fun approvalsSendTheStatusAndDecodeShownValues() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/console/v1/approvals/search", request.url.encodedPath)
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            assertEquals("""{"status":"approved","page":2}""", request.body.toByteArray().decodeToString())
            respond(
                """{"data":{"items":[{"id":"r1","status":"approved","garage":{"id":"g1","name":"Test Garage","code":"TST001"},"type":"GSTIN Change","label":"GSTIN","createdAt":"2026-12-01T05:00:00Z","current":{"text":"Not set","mono":false,"empty":true},"requested":{"text":"27 AAPFU 0939F 1ZV","mono":true,"empty":false},"filed":{"text":"Not set","mono":false,"empty":true},"stale":false,"targetMissing":false,"invalid":null,"warnings":[]}],"page":2,"limit":20,"total":21,"counts":{"pending":3,"approved":21,"rejected":0}}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val page = client(engine).searchApprovals(ApprovalSearch(status = "approved", page = 2))
        val item = page.items.single()
        assertTrue(item.requested.mono)
        assertTrue(item.current.empty)
        assertNull(item.invalid)
        assertEquals(3, page.counts.pending)
    }

    @Test
    fun masterSearchGoesToTheAreaAndSendsTheKind() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/master/vehicles/search", request.url.encodedPath)
            assertEquals("", request.url.encodedQuery)
            assertEquals("""{"kind":"models","q":"test","withSummary":true}""", request.body.toByteArray().decodeToString())
            respond(
                """{"data":{"items":[{"id":"m1","name":"Test Model","detail":"Test Make · Sedan","meta":"2 variants","status":"active"}],"page":1,"limit":25,"total":1,"stats":[{"label":"Makes","value":4}]}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val page = client(engine).searchMaster("vehicles", MasterSearch(kind = "models", query = "test", withSummary = true))
        assertEquals("Test Make · Sedan", page.items.single().detail)
        assertEquals(4, page.stats?.single()?.value)
    }

    @Test
    fun servicesAreSearchedLikeTheOtherMasterLists() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/console/v1/master/services/search", request.url.encodedPath)
            assertEquals("""{"kind":"services","q":"alignment"}""", request.body.toByteArray().decodeToString())
            respond(
                """{"data":{"items":[{"id":"s1","name":"Wheel Alignment","detail":"Mechanical · SAC 9987","meta":"₹1,500 · 1 hr 30 min · 3 garages","status":"active"}],"page":1,"limit":25,"total":1,"stats":null}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val page = client(engine).searchMaster("services", MasterSearch(kind = "services", query = "alignment"))
        assertEquals("₹1,500 · 1 hr 30 min · 3 garages", page.items.single().meta)
        assertNull(page.stats)
    }

    @Test
    fun featuresComeInTheirCategories() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/features", request.url.encodedPath)
            respond(
                """{"data":{"garages":2,"modules":[{"key":"vehicles","label":"Vehicles","group":"operation","groupLabel":"Operations","on":2,"overridden":0},{"key":"check_in","label":"Check-In","group":"service","groupLabel":"Service Operations","on":1,"overridden":1},{"key":"qc","label":"Quality Control","group":"service","groupLabel":"Service Operations","on":0,"overridden":0}]}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val groups = featureGroups(client(engine).features().modules) { it.groupLabel }
        assertEquals(listOf("Operations", "Service Operations"), groups.map { it.label })
        assertEquals(listOf("check_in", "qc"), groups[1].modules.map { it.key })
    }

    @Test
    fun featuresFromAnOlderServerAreOneUntitledList() {
        val modules = listOf(FeatureModule("vehicles", "Vehicles"), FeatureModule("qc", "Quality Control"))
        assertEquals(listOf(FeatureGroup<FeatureModule>(null, modules)), featureGroups(modules) { it.groupLabel })
    }

    @Test
    fun plansKeepContactSalesAndUnlimitedAsNull() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/console/v1/plans", request.url.encodedPath)
            respond(
                """{"data":{"plans":[{"id":"p1","code":"enterprise","name":"Enterprise","priceMonthly":null,"priceYearly":null,"maxBranches":null,"maxStaff":null,"maxVehiclesPerMonth":null,"trialDays":0,"isPopular":false,"isPublic":false,"isActive":true,"liveGarages":0}],"addons":[],"totals":{"live":0,"trialing":0,"pastDue":0,"mrr":0,"unpriced":0}}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val plan = client(engine).plans().plans.single()
        assertNull(plan.priceMonthly)
        assertNull(plan.maxBranches)
    }

    @Test
    fun subscriptionAndAdminSearchesKeepTheQueryOutOfTheUrl() = runTest {
        val engine = MockEngine { request ->
            assertEquals("", request.url.encodedQuery)
            assertTrue(request.body.toByteArray().decodeToString().contains(""""q":"tst""""))
            respond("""{"data":{"items":[],"page":1,"limit":25,"total":0}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val api = client(engine)
        assertEquals(0, api.searchSubscriptions(SubscriptionSearch(query = "tst", status = "live")).total)
        assertEquals(0, api.searchAdmins(AdminSearch(query = "tst")).total)
    }

    @Test
    fun garageFeaturesEncodesTheIdAndReadsOverrides() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/features/garages/a%2Fb", request.url.encodedPath)
            respond(
                """{"data":{"garage":{"id":"g1","name":"Test Garage","code":"TST001","status":"active"},"plan":null,"modules":[{"key":"reports","label":"Reports","alwaysOn":false,"planDefault":false,"override":{"enabled":true,"reason":"Pilot","updatedAt":"2026-12-01T05:00:00Z"},"effective":true}]}}""",
                HttpStatusCode.OK, jsonHeaders,
            )
        }
        val features = client(engine).garageFeatures("a/b")
        assertNull(features.plan)
        assertEquals("Pilot", features.modules.single().override?.reason)
    }

    @Test
    fun anAreaTheAdminLacksIsForbidden() = runTest {
        val engine = MockEngine { respond("""{"error":{"code":"forbidden","message":"You don't have access to this area."}}""", HttpStatusCode.Forbidden, jsonHeaders) }
        val e = assertFailsWith<ApiException> { client(engine).branding() }
        assertEquals(ApiException.FORBIDDEN, e.code)
        assertEquals("tok.sig", session.token(), "a 403 keeps the session")
    }
}
