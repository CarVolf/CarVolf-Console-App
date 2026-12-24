package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.AddonInput
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.BillingCycles
import com.carvolf.volfconsole.shared.api.MOVE_GARAGES
import com.carvolf.volfconsole.shared.api.PlanInput
import com.carvolf.volfconsole.shared.api.forItsCycle
import com.carvolf.volfconsole.shared.api.paiseToRupeeInput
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

/** Plan and add-on writes: path, method, body as the web's form sends it, and refusals. */
class PlanWriteApiTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val session = InMemorySessionStore().apply { saveToken("tok.sig") }
    private fun client(engine: MockEngine) = ApiClient(ApiConfig("https://console.example/"), session, engine)

    private val plan = PlanInput(
        code = "pro", name = "Pro", description = "", priceMonthly = "2999", priceYearly = "2499.50",
        maxBranches = "3", maxStaff = "", maxVehiclesPerMonth = "", trialDays = "30", sortOrder = "2",
        isPopular = true, isPublic = true, isActive = true,
    )

    @Test
    fun paiseBecomeRupeesAsTheWebFormShowsThem() {
        assertEquals("2999", paiseToRupeeInput(299_900))
        assertEquals("2999.50", paiseToRupeeInput(299_950))
        assertEquals("0.05", paiseToRupeeInput(5))
        assertEquals("0", paiseToRupeeInput(0))
        assertEquals("", paiseToRupeeInput(null))
    }

    @Test
    fun aNewPlanIsPostedWithTheFormsTextAndNoAddonIdsWhenLeftOut() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/console/v1/plans", request.url.encodedPath)
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            assertEquals(
                """{"code":"pro","name":"Pro","description":"","priceMonthly":"2999","priceYearly":"2499.50","maxBranches":"3","maxStaff":"","maxVehiclesPerMonth":"","trialDays":"30","sortOrder":"2","isPopular":true,"isPublic":true,"isActive":true}""",
                request.body.toByteArray().decodeToString(),
            )
            respond("""{"data":{"id":"p1"},"message":"Pro created. Choose its modules in Plan Access."}""", HttpStatusCode.Created, jsonHeaders)
        }
        assertEquals("Pro created. Choose its modules in Plan Access.", client(engine).savePlan(null, plan))
    }

    @Test
    fun anEditIsPutToThePlanWithItsAddOns() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/console/v1/plans/p1", request.url.encodedPath)
            assertTrue(request.body.toByteArray().decodeToString().endsWith(""","addonIds":["a1","a2"]}"""))
            respond("""{"data":{"id":"p1"},"message":"Pro saved."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Pro saved.", client(engine).savePlan("p1", plan.copy(addonIds = listOf("a1", "a2"))))
    }

    @Test
    fun aPlanIsSentWithItsCycleAndOnlyThatCyclesPrice() = runTest {
        val bodies = mutableListOf<String>()
        val engine = MockEngine { request ->
            bodies += request.body.toByteArray().decodeToString()
            respond("""{"data":{"id":"p1"},"message":"Pro saved."}""", HttpStatusCode.OK, jsonHeaders)
        }
        client(engine).savePlan(null, plan.copy(billingCycle = "yearly").forItsCycle())
        client(engine).savePlan(null, plan.copy(billingCycle = "infinite").forItsCycle())
        assertTrue(bodies[0].contains(""""billingCycle":"yearly","priceMonthly":"","priceYearly":"2499.50""""), bodies[0])
        assertTrue(bodies[1].contains(""""billingCycle":"infinite","priceMonthly":"","priceYearly":"""""), bodies[1])
        assertTrue(bodies[1].contains(""""trialDays":"0","sortOrder":"2","isPopular":false,"isPublic":false,"isActive":true"""), bodies[1])
    }

    @Test
    fun anOlderPlanKeepsBothPricesAndLeavesTheCycleOut() {
        assertEquals(plan, plan.forItsCycle())
        assertEquals("" to "2999", plan.copy(billingCycle = "monthly").forItsCycle().let { it.priceYearly to it.priceMonthly })
    }

    @Test
    fun aPlanIsSoldOnItsOwnCycleOrOnBothWhenItHasNone() {
        assertEquals(listOf("monthly", "yearly"), BillingCycles.all.filter { BillingCycles.offers(null, it) })
        for (c in BillingCycles.all) assertEquals(listOf(c), BillingCycles.all.filter { BillingCycles.offers(c, it) })
        assertTrue(BillingCycles.neverEnds("9999-12-31T00:00:00.000Z"))
        assertEquals(false, BillingCycles.neverEnds("2027-01-24T09:00:00.000Z"))
    }

    @Test
    fun infiniteIsListedLastAsASymbolAndReadAsAWord() {
        assertEquals(listOf("Monthly", "Yearly", "∞"), BillingCycles.choices(both = false).map(BillingCycles::label))
        assertEquals(listOf("Monthly", "Yearly", "Monthly and Yearly", "∞"), BillingCycles.choices(both = true).map(BillingCycles::label))
        assertEquals(listOf(null, null, null, "Infinite"), BillingCycles.choices(both = true).map(BillingCycles::spoken))
    }

    @Test
    fun aRefusedCycleComesBackOnItsField() = runTest {
        val message = "1 garage has asked for this plan with yearly billing. Approve or reject the request first."
        val engine = MockEngine {
            respond("""{"error":{"code":"validation_failed","message":"$message","fieldErrors":{"billingCycle":["$message"]}}}""", HttpStatusCode.UnprocessableEntity, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { client(engine).savePlan("p1", plan.copy(billingCycle = "monthly").forItsCycle()) }
        assertEquals(listOf(message), e.fieldErrors["billingCycle"])
    }

    @Test
    fun aCycleThatMovesGaragesNamesThemAndIsSentAgainOnceConfirmed() = runTest {
        val bodies = mutableListOf<String>()
        val engine = MockEngine { request ->
            bodies += request.body.toByteArray().decodeToString()
            if (bodies.size == 1) {
                respond("""{"error":{"code":"validation_failed","message":"2 garages on this plan will move from monthly to yearly billing. Confirm to save.","fieldErrors":{"moveGarages":["Balaji Auto Works","Kulkarni Auto Care"]}}}""", HttpStatusCode.UnprocessableEntity, jsonHeaders)
            } else {
                respond("""{"data":{"id":"p1"},"message":"Pro saved. 2 garages moved to its new billing."}""", HttpStatusCode.OK, jsonHeaders)
            }
        }
        val input = plan.copy(billingCycle = "yearly").forItsCycle()
        val api = client(engine)
        val e = assertFailsWith<ApiException> { api.savePlan("p1", input) }
        assertEquals(listOf("Balaji Auto Works", "Kulkarni Auto Care"), e.fieldErrors[MOVE_GARAGES])
        assertEquals("Pro saved. 2 garages moved to its new billing.", api.savePlan("p1", input.copy(moveGarages = true)))
        assertTrue("moveGarages" !in bodies[0], bodies[0])
        assertEquals(bodies[0].dropLast(1) + ""","moveGarages":true}""", bodies[1])
    }

    @Test
    fun theMoveQuestionSaysWhatHappensAndToWhom() {
        assertEquals("Move 1 garage to Infinite billing?", BillingCycles.moveTitle(1, "infinite"))
        assertEquals("Move 6 garages to Yearly billing?", BillingCycles.moveTitle(6, "yearly"))
        assertTrue(BillingCycles.moveDescription(listOf("A"), from = null, to = "infinite").startsWith("They keep this plan free, with no expiry."))
        assertTrue("A paid period starts today" in BillingCycles.moveDescription(listOf("A"), from = "infinite", to = "monthly"))
        val six = BillingCycles.moveDescription(listOf("A", "B", "C", "D", "E", "F"), from = "monthly", to = "yearly")
        assertTrue("keep their current end date" in six)
        assertTrue(six.endsWith("A, B, C, D, E and 1 more"), six)
    }

    @Test
    fun aPlanGaragesAreOnIsRefused() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Delete, request.method)
            assertEquals("/api/console/v1/plans/p1", request.url.encodedPath)
            respond("""{"error":{"code":"rejected","message":"2 garages are on Pro. Move them to another plan first, or set this plan Inactive."}}""", HttpStatusCode.Conflict, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { client(engine).deletePlan("p1") }
        assertEquals(409, e.status)
    }

    @Test
    fun aLockedAddOnCodeComesBackOnTheCodeField() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/console/v1/plans/addons/a1", request.url.encodedPath)
            assertEquals("""{"code":"branch_x","name":"Extra Branch","unit":"branch","price":"499","isActive":true}""", request.body.toByteArray().decodeToString())
            respond("""{"error":{"code":"validation_failed","message":"Garages have used this add-on, so its code can't change.","fieldErrors":{"code":["Garages have used this add-on, so its code can't change."]}}}""", HttpStatusCode.UnprocessableEntity, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { client(engine).saveAddon("a1", AddonInput("branch_x", "Extra Branch", "branch", "499", true)) }
        assertEquals(422, e.status)
        assertEquals(listOf("Garages have used this add-on, so its code can't change."), e.fieldErrors["code"])
    }

    @Test
    fun anAddOnIsDeletedAtItsPath() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Delete, request.method)
            assertEquals("/api/console/v1/plans/addons/a1", request.url.encodedPath)
            respond("""{"data":null,"message":"Add-on deleted."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Add-on deleted.", client(engine).deleteAddon("a1"))
    }

    @Test
    fun anOlderServersPlansLeaveTheEditFieldsAtTheirDefaults() = runTest {
        val engine = MockEngine {
            respond("""{"data":{"plans":[{"id":"p1","code":"pro","name":"Pro"}],"addons":[],"totals":{}}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val p = client(engine).plans().plans.single()
        assertEquals(0, p.sortOrder)
        assertEquals(false, p.everUsed)
        assertNull(p.addonIds)
        assertNull(p.billingCycle)
    }
}
