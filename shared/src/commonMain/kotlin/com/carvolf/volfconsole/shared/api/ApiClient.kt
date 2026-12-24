package com.carvolf.volfconsole.shared.api

import com.carvolf.volfconsole.shared.auth.SessionStore
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * The console app's API client (/api/console/v1, BMS-CarVolf docs/architecture/console-mobile-api.md). Signing in
 * takes two calls: [passwordStep] returns a challenge, [codeStep] trades it and a code for the session token. Every
 * other call sends that token; the server checks on every request that the person is an active console admin with
 * the area. A 401 on a signed-in call clears the stored session, which sends the app back to sign-in.
 *
 * Redirects are never followed: until a server has this API, the console answers its paths with a redirect to the
 * web sign-in page, which must read as "not connected", not as an unreadable answer. Nothing here logs a token, a
 * challenge, a code or a body.
 */
class ApiClient(
    private val config: ApiConfig,
    private val session: SessionStore,
    engine: HttpClientEngine? = null,
) {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val http: HttpClient = engine?.let { HttpClient(it) { setUp() } } ?: HttpClient { setUp() }

    private fun HttpClientConfig<*>.setUp() {
        expectSuccess = false
        followRedirects = false
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            connectTimeoutMillis = 15_000
            // Without this OkHttp keeps its own 10 s read timeout, which cuts off a sign-in while the server wakes
            // from idle (cold function plus a suspended database) long before the 30 s request budget.
            socketTimeoutMillis = 30_000
            requestTimeoutMillis = 30_000
        }
        defaultRequest {
            url(config.baseUrl.trimEnd('/') + "/")
            header(HttpHeaders.UserAgent, config.userAgent)
            if (config.vercelBypass.isNotBlank()) header("x-vercel-protection-bypass", config.vercelBypass)
        }
    }

    /**
     * Email and password, with this phone's trusted-device token if it has one. Answers with the challenge for
     * [codeStep], or on a trusted phone with the session itself (see [PasswordStep]).
     */
    suspend fun passwordStep(email: String, password: String, deviceToken: String? = null): PasswordStep =
        call(PasswordStep.serializer(), authenticated = false) {
            http.post("$BASE/auth/sign-in") {
                contentType(ContentType.Application.Json)
                setBody(PasswordRequest(email, password, deviceToken))
            }
        }

    /** The code for a [PasswordStep.challenge]. Answers with the session token; [trustDevice] asks for a device token too. */
    suspend fun codeStep(method: CodeMethod, challenge: String, code: String, trustDevice: Boolean = false): SignedIn =
        call(SignedIn.serializer(), authenticated = false) {
            http.post("$BASE/auth/two-factor/${method.path}") {
                contentType(ContentType.Application.Json)
                setBody(CodeRequest(challenge, code, trustDevice.takeIf { it && method == CodeMethod.Authenticator }))
            }
        }

    /** Registers this phone's sign-in key ([publicKey], base64 SPKI) for the signed-in admin. */
    suspend fun enrolFingerprint(publicKey: String) {
        write("$BASE/auth/fingerprint", FingerprintKeyRequest(publicKey))
    }

    suspend fun forgetFingerprint(publicKey: String) {
        write("$BASE/auth/fingerprint/forget", FingerprintKeyRequest(publicKey))
    }

    /** What this phone's key must sign, once, within two minutes. */
    suspend fun fingerprintChallenge(publicKey: String): String =
        call(FingerprintChallenge.serializer(), authenticated = false) {
            http.post("$BASE/auth/fingerprint/challenge") {
                contentType(ContentType.Application.Json)
                setBody(FingerprintKeyRequest(publicKey))
            }
        }.challenge

    /** The signed [challenge] for a new session, with no password or code. */
    suspend fun fingerprintSignIn(publicKey: String, challenge: String, signature: String): SignedIn =
        call(SignedIn.serializer(), authenticated = false) {
            http.post("$BASE/auth/fingerprint/sign-in") {
                contentType(ContentType.Application.Json)
                setBody(FingerprintSignInRequest(publicKey, challenge, signature))
            }
        }

    suspend fun signOut() {
        call(JsonElement.serializer(), authenticated = true) {
            http.post("$BASE/auth/sign-out") { withSession() }
        }
    }

    suspend fun me(): Me = call(Me.serializer(), authenticated = true) {
        http.get("$BASE/me") { withSession() }
    }

    suspend fun searchGarages(search: GarageSearch): GaragePage = call(GaragePage.serializer(), authenticated = true) {
        http.post("$BASE/garages/search") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(search)
        }
    }

    suspend fun garage(id: String): GarageDetail = call(GarageDetail.serializer(), authenticated = true) {
        http.get("$BASE/garages/${id.encodeURLPathPart()}") { withSession() }
    }

    suspend fun searchApprovals(search: ApprovalSearch): ApprovalPage = call(ApprovalPage.serializer(), authenticated = true) {
        http.post("$BASE/approvals/search") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(search)
        }
    }

    suspend fun plans(): PlansOverview = call(PlansOverview.serializer(), authenticated = true) {
        http.get("$BASE/plans") { withSession() }
    }

    suspend fun searchSubscriptions(search: SubscriptionSearch): SubscriptionPage = call(SubscriptionPage.serializer(), authenticated = true) {
        http.post("$BASE/plans/subscriptions/search") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(search)
        }
    }

    suspend fun features(): FeaturesOverview = call(FeaturesOverview.serializer(), authenticated = true) {
        http.get("$BASE/features") { withSession() }
    }

    suspend fun garageFeatures(garageId: String): GarageFeatures = call(GarageFeatures.serializer(), authenticated = true) {
        http.get("$BASE/features/garages/${garageId.encodeURLPathPart()}") { withSession() }
    }

    suspend fun searchAdmins(search: AdminSearch): AdminPage = call(AdminPage.serializer(), authenticated = true) {
        http.post("$BASE/admins/search") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(search)
        }
    }

    suspend fun branding(): Branding = call(Branding.serializer(), authenticated = true) {
        http.get("$BASE/branding") { withSession() }
    }

    /** [area] is locations, vehicles, parts or services; [MasterSearch.kind] picks the list within it. */
    suspend fun searchMaster(area: String, search: MasterSearch): MasterPage = call(MasterPage.serializer(), authenticated = true) {
        http.post("$BASE/master/${area.encodeURLPathPart()}/search") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(search)
        }
    }

    suspend fun servicesMaster(): ServicesMaster = call(ServicesMaster.serializer(), authenticated = true) {
        http.get("$BASE/master/services") { withSession() }
    }

    // Writes. Each answers with the server's own message ("Change approved and applied."), shown as a toast. The
    // server runs the web's action, so the same rules and audit apply; a refusal is an ApiException (409, or 422 with
    // fieldErrors for the dialog's field).

    suspend fun approveChange(id: String, change: ApproveChange): String = write("$BASE/approvals/${id.encodeURLPathPart()}/approve", change)

    suspend fun rejectChange(id: String, change: RejectChange): String = write("$BASE/approvals/${id.encodeURLPathPart()}/reject", change)

    suspend fun approveGarage(id: String): String = write<JsonElement>("$BASE/garages/${id.encodeURLPathPart()}/approve", null)

    suspend fun setGarageStatus(id: String, change: GarageStatusChange): String = write("$BASE/garages/${id.encodeURLPathPart()}/status", change)

    /** Switch modules on or off for one garage, or back to its plan. */
    suspend fun changeGarageFeatures(garageId: String, change: FeatureChange): String =
        write("$BASE/features/garages/${garageId.encodeURLPathPart()}", change)

    /** Every state's id and name, for the city form. */
    suspend fun stateOptions(): List<StateOption> = call(StateOptions.serializer(), authenticated = true) {
        http.get("$BASE/master/locations/states") { withSession() }
    }.items

    /** Add a state ([id] null) or edit one. */
    suspend fun saveState(id: String?, input: StateInput): String =
        write(locationPath("states", id), input, if (id == null) HttpMethod.Post else HttpMethod.Put)

    /** Add a city ([id] null) or edit one. */
    suspend fun saveCity(id: String?, input: CityInput): String =
        write(locationPath("cities", id), input, if (id == null) HttpMethod.Post else HttpMethod.Put)

    /** Super Admin only, and never forced: the server refuses a state or city garages use. */
    suspend fun deleteState(id: String): String = write<JsonElement>(locationPath("states", id), null, HttpMethod.Delete)

    suspend fun deleteCity(id: String): String = write<JsonElement>(locationPath("cities", id), null, HttpMethod.Delete)

    private fun locationPath(kind: String, id: String?) =
        "$BASE/master/locations/$kind" + (id?.let { "/${it.encodeURLPathPart()}" } ?: "")

    /** Add a part category ([id] null) or edit one. */
    suspend fun savePartCategory(id: String?, input: PartCategoryInput): String =
        write(partsPath("categories", id), input, if (id == null) HttpMethod.Post else HttpMethod.Put)

    /** Add a part brand ([id] null) or edit one. */
    suspend fun savePartBrand(id: String?, input: PartBrandInput): String =
        write(partsPath("brands", id), input, if (id == null) HttpMethod.Post else HttpMethod.Put)

    /** Super Admin only, and never forced: the server refuses a category or brand garages' parts use. */
    suspend fun deletePartCategory(id: String): String = write<JsonElement>(partsPath("categories", id), null, HttpMethod.Delete)

    suspend fun deletePartBrand(id: String): String = write<JsonElement>(partsPath("brands", id), null, HttpMethod.Delete)

    private fun partsPath(kind: String, id: String?) =
        "$BASE/master/parts/$kind" + (id?.let { "/${it.encodeURLPathPart()}" } ?: "")

    /** Add a plan ([id] null) or edit one. Super Admin only; the server refuses anyone else (403). */
    suspend fun savePlan(id: String?, input: PlanInput): String =
        write(plansPath(id), input, if (id == null) HttpMethod.Post else HttpMethod.Put)

    /** Refused (409) while garages are on it; one they used before is archived. Super Admin only. */
    suspend fun deletePlan(id: String): String = write<JsonElement>(plansPath(id), null, HttpMethod.Delete)

    /** Add an add-on ([id] null) or edit one. Super Admin only. */
    suspend fun saveAddon(id: String?, input: AddonInput): String =
        write(addonsPath(id), input, if (id == null) HttpMethod.Post else HttpMethod.Put)

    /** Refused (409) once garages have bought it: mark it inactive instead. Super Admin only. */
    suspend fun deleteAddon(id: String): String = write<JsonElement>(addonsPath(id), null, HttpMethod.Delete)

    private fun plansPath(id: String?) = "$BASE/plans" + (id?.let { "/${it.encodeURLPathPart()}" } ?: "")

    private fun addonsPath(id: String?) = "$BASE/plans/addons" + (id?.let { "/${it.encodeURLPathPart()}" } ?: "")

    /** The console roles an Admin's access can follow, for the access form. */
    suspend fun adminOptions(): AdminOptions = call(AdminOptions.serializer(), authenticated = true) {
        http.get("$BASE/admins/options") { withSession() }
    }

    /** Change an admin's role and areas. Super Admin only; nobody changes their own role, one Super Admin must remain. */
    suspend fun updateAdminAccess(id: String, input: AdminAccessInput): String =
        write("$BASE/admins/${id.encodeURLPathPart()}", input, HttpMethod.Patch)

    /** "active" or "disabled". Disabling signs them out of the console at once. Super Admin only. */
    suspend fun setAdminStatus(id: String, status: String): String =
        write("$BASE/admins/${id.encodeURLPathPart()}/status", AdminStatusChange(status))

    /** Clear someone's two-step sign-in (a lost phone); they set it up again at their next sign-in. Super Admin only. */
    suspend fun resetAdminTwoFactor(id: String, reason: String): String =
        write("$BASE/admins/${id.encodeURLPathPart()}/reset-two-factor", TwoFactorReset(reason))

    /** Switch modules for every garage. Sends allGarages: true, which the server requires for this. */
    suspend fun changeEveryGaragesFeatures(change: FeatureChange): String =
        write("$BASE/features", AllGaragesFeatureChange(allGarages = true, change.moduleKeys, change.target, change.reason))

    private suspend inline fun <reified B : Any> write(path: String, body: B?, method: HttpMethod = HttpMethod.Post): String =
        callEnvelope(JsonElement.serializer().nullable, authenticated = true) {
            http.request(path) {
                this.method = method
                withSession()
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
        }.message ?: "Done."

    private fun HttpRequestBuilder.withSession() {
        session.token()?.let { bearerAuth(it) }
    }

    private suspend fun <T> call(
        serializer: KSerializer<T>,
        authenticated: Boolean,
        request: suspend () -> HttpResponse,
    ): T = callEnvelope(serializer, authenticated, request).data

    private suspend fun <T> callEnvelope(
        serializer: KSerializer<T>,
        authenticated: Boolean,
        request: suspend () -> HttpResponse,
    ): Envelope<T> {
        val response = try {
            request()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The cause goes to the log (logcat on Android) so a failure that never reaches the server can be
            // told apart: DNS, TLS, timeout, or a bug building the request. It names no body, so no password.
            println("CarVolf API: request failed before an answer: ${e::class.simpleName}")
            throw ApiException(0, ApiException.NETWORK, "Can't reach CarVolf. Check the connection and try again.", cause = e)
        }
        val status = response.status.value
        if (status in 300..399) throw notConnected(status)
        val text = response.bodyAsText()
        if (response.status.isSuccess()) {
            return try {
                json.decodeFromString(Envelope.serializer(serializer), text)
            } catch (e: SerializationException) {
                // A 200 that isn't the API's envelope is a web page: this server doesn't have the API.
                if (!text.trimStart().startsWith("{")) throw notConnected(status)
                throw ApiException(status, ApiException.UNEXPECTED, "The server sent an answer the app can't read. Update the app.")
            } catch (e: IllegalArgumentException) {
                if (!text.trimStart().startsWith("{")) throw notConnected(status)
                throw ApiException(status, ApiException.UNEXPECTED, "The server sent an answer the app can't read. Update the app.")
            }
        }
        val error = try {
            json.decodeFromString(ErrorEnvelope.serializer(), text).error
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
        // Switched off, the API answers 404 to every path, sign-in included.
        if (error == null && status == 404 || !authenticated && status == 404) throw notConnected(status)
        if (authenticated && status == 401) session.clear()
        throw ApiException(
            status = status,
            code = error?.code ?: ApiException.UNEXPECTED,
            message = error?.message ?: "The server answered $status. Try again in a minute.",
            fieldErrors = error?.fieldErrors ?: emptyMap(),
            retryAfterSeconds = response.headers[HttpHeaders.RetryAfter]?.toIntOrNull(),
        )
    }

    private fun notConnected(status: Int) = ApiException(
        status,
        ApiException.NOT_CONNECTED,
        "This server doesn't have the CarVolf Console app's API yet. Use the console on the web for now.",
    )

    private companion object {
        const val BASE = "api/console/v1"
    }
}
