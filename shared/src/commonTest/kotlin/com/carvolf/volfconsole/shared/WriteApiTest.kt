package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.ApproveChange
import com.carvolf.volfconsole.shared.api.CityInput
import com.carvolf.volfconsole.shared.api.FeatureChange
import com.carvolf.volfconsole.shared.api.GarageStatusChange
import com.carvolf.volfconsole.shared.api.MasterPage
import com.carvolf.volfconsole.shared.api.PartBrandInput
import com.carvolf.volfconsole.shared.api.PartCategoryInput
import com.carvolf.volfconsole.shared.api.RejectChange
import com.carvolf.volfconsole.shared.api.StateInput
import com.carvolf.volfconsole.shared.auth.InMemorySessionStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Approvals and garage-status writes: path, body, token, the server's message back, and refusals as ApiException. */
class WriteApiTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val session = InMemorySessionStore().apply { saveToken("tok.sig") }
    private fun client(engine: MockEngine) = ApiClient(ApiConfig("https://console.example/"), session, engine)

    @Test
    fun approveSendsTheNoteAndReturnsTheServersMessage() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/console/v1/approvals/r1/approve", request.url.encodedPath)
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            assertEquals("""{"note":"Matches the certificate","acknowledgeStale":true}""", request.body.toByteArray().decodeToString())
            respond("""{"data":{},"message":"Change approved and applied."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Change approved and applied.", client(engine).approveChange("r1", ApproveChange("Matches the certificate", acknowledgeStale = true)))
    }

    @Test
    fun rejectAcceptsANullData() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/approvals/r1/reject", request.url.encodedPath)
            assertEquals("""{"note":"Not the registered name"}""", request.body.toByteArray().decodeToString())
            respond("""{"data":null,"message":"Change rejected. The current value stays."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Change rejected. The current value stays.", client(engine).rejectChange("r1", RejectChange("Not the registered name")))
    }

    @Test
    fun approveGarageSendsNoBody() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/garages/g1/approve", request.url.encodedPath)
            assertEquals("", request.body.toByteArray().decodeToString())
            respond("""{"data":null,"message":"Test Garage approved."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Test Garage approved.", client(engine).approveGarage("g1"))
    }

    @Test
    fun aMissingReasonComesBackAsAFieldError() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/garages/g1/status", request.url.encodedPath)
            assertEquals("""{"status":"suspended"}""", request.body.toByteArray().decodeToString())
            respond("""{"error":{"code":"validation_failed","message":"Check the highlighted fields.","fieldErrors":{"reason":["Enter a reason."]}}}""", HttpStatusCode.UnprocessableEntity, jsonHeaders)
        }
        val e = assertFailsWith<ApiException> { client(engine).setGarageStatus("g1", GarageStatusChange("suspended")) }
        assertEquals(422, e.status)
        assertEquals(listOf("Enter a reason."), e.fieldErrors["reason"])
    }

    @Test
    fun aBusinessRefusalKeepsTheServersWords() = runTest {
        val engine = MockEngine { respond("""{"error":{"code":"rejected","message":"This request was already decided."}}""", HttpStatusCode.Conflict, jsonHeaders) }
        val e = assertFailsWith<ApiException> { client(engine).approveChange("r1", ApproveChange()) }
        assertEquals("rejected", e.code)
        assertEquals("This request was already decided.", e.message)
    }

    @Test
    fun oneGaragesFeaturesGoToItsOwnPath() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/console/v1/features/garages/g1", request.url.encodedPath)
            assertEquals("""{"moduleKeys":["inventory"],"target":"off","reason":"Owner asked"}""", request.body.toByteArray().decodeToString())
            respond("""{"data":{"garages":1,"changes":1},"message":"Inventory turned off."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Inventory turned off.", client(engine).changeGarageFeatures("g1", FeatureChange(listOf("inventory"), "off", "Owner asked")))
    }

    @Test
    fun everyGarageAlwaysSendsAllGaragesTrue() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/console/v1/features", request.url.encodedPath)
            assertEquals("""{"allGarages":true,"moduleKeys":["inventory"],"target":"plan"}""", request.body.toByteArray().decodeToString())
            respond("""{"data":{"garages":3,"changes":3},"message":"Inventory follows the plan again for 3 garages."}""", HttpStatusCode.OK, jsonHeaders)
        }
        assertEquals("Inventory follows the plan again for 3 garages.", client(engine).changeEveryGaragesFeatures(FeatureChange(listOf("inventory"), "plan")))
    }

    @Test
    fun aNewStateIsAPostAndAnEditIsAPutToItsId() = runTest {
        val seen = mutableListOf<String>()
        val engine = MockEngine { request ->
            seen += "${request.method.value} ${request.url.encodedPath} ${request.body.toByteArray().decodeToString()}"
            respond("""{"data":{"id":"s1"},"message":"State saved."}""", HttpStatusCode.OK, jsonHeaders)
        }
        val input = StateInput("Test State", "ZZ", "98", isUnionTerritory = false)
        assertEquals("State saved.", client(engine).saveState(null, input))
        client(engine).saveState("s1", input.copy(isUnionTerritory = true))
        val body = """{"name":"Test State","code":"ZZ","gstCode":"98","isUnionTerritory":"""
        assertEquals(listOf("POST /api/console/v1/master/locations/states ${body}false}", "PUT /api/console/v1/master/locations/states/s1 ${body}true}"), seen)
    }

    @Test
    fun aCityCarriesItsStateAndADeleteSendsNoBody() = runTest {
        val seen = mutableListOf<String>()
        val engine = MockEngine { request ->
            seen += "${request.method.value} ${request.url.encodedPath} ${request.body.toByteArray().decodeToString()}"
            respond("""{"data":null,"message":"Done."}""", HttpStatusCode.OK, jsonHeaders)
        }
        client(engine).saveCity(null, CityInput("s1", "Test City"))
        client(engine).deleteCity("c1")
        client(engine).deleteState("s1")
        assertEquals(
            listOf(
                """POST /api/console/v1/master/locations/cities {"stateId":"s1","name":"Test City"}""",
                "DELETE /api/console/v1/master/locations/cities/c1 ",
                "DELETE /api/console/v1/master/locations/states/s1 ",
            ),
            seen,
        )
    }

    @Test
    fun partCategoriesAndBrandsGoToTheirOwnPathsWithTheTaxRateAsAString() = runTest {
        val seen = mutableListOf<String>()
        val engine = MockEngine { request ->
            seen += "${request.method.value} ${request.url.encodedPath} ${request.body.toByteArray().decodeToString()}"
            respond("""{"data":{"id":"x1"},"message":"Saved."}""", HttpStatusCode.OK, jsonHeaders)
        }
        val api = client(engine)
        assertEquals("Saved.", api.savePartCategory(null, PartCategoryInput("Filters", "8421", "1800")))
        api.savePartCategory("c1", PartCategoryInput("Filters", "", ""))
        api.savePartBrand(null, PartBrandInput("Test Brand", isOem = true))
        api.savePartBrand("b1", PartBrandInput("Test Brand", isOem = false))
        api.deletePartCategory("c1")
        api.deletePartBrand("b1")
        assertEquals(
            listOf(
                """POST /api/console/v1/master/parts/categories {"name":"Filters","hsnCode":"8421","defaultTaxRate":"1800"}""",
                """PUT /api/console/v1/master/parts/categories/c1 {"name":"Filters","hsnCode":"","defaultTaxRate":""}""",
                """POST /api/console/v1/master/parts/brands {"name":"Test Brand","isOem":true}""",
                """PUT /api/console/v1/master/parts/brands/b1 {"name":"Test Brand","isOem":false}""",
                "DELETE /api/console/v1/master/parts/categories/c1 ",
                "DELETE /api/console/v1/master/parts/brands/b1 ",
            ),
            seen,
        )
    }

    @Test
    fun aCategoryWithoutAnHsnCodeDecodesItsValueAsNull() {
        val page = Json { ignoreUnknownKeys = true }.decodeFromString(
            MasterPage.serializer(),
            """{"items":[{"id":"c1","name":"Filters","detail":null,"meta":"0 parts","status":null,"values":{"name":"Filters","hsnCode":null,"defaultTaxRate":"1800"}}]}""",
        )
        val values = page.items.single().values!!
        assertEquals(null, values["hsnCode"]!!.contentOrNull)
        assertEquals("1800", values["defaultTaxRate"]!!.content)
    }

    @Test
    fun aRowsEditValuesArePlainStringsAndBooleans() {
        val page = Json { ignoreUnknownKeys = true }.decodeFromString(
            MasterPage.serializer(),
            """{"items":[{"id":"s1","name":"Test State","detail":"ZZ · GST 98","meta":null,"status":null,"values":{"name":"Test State","code":"ZZ","gstCode":"98","isUnionTerritory":true}}]}""",
        )
        val values = page.items.single().values!!
        assertEquals("ZZ", values["code"]!!.content)
        assertEquals(true, values["isUnionTerritory"]!!.content.toBoolean())
    }
}
