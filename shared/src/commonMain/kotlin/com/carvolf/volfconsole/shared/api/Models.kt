package com.carvolf.volfconsole.shared.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * The console app's API (/api/console/v1), as BMS-CarVolf's docs/architecture/console-mobile-api.md defines it.
 * Ids are UUIDs, instants ISO 8601 UTC, money integer paise.
 */

/** Success body: { "data": ..., "message"?: "..." }. */
@Serializable
internal data class Envelope<T>(val data: T, val message: String? = null)

/** Failure body: { "error": { "code", "message", "fieldErrors"? } }. */
@Serializable
internal data class ErrorEnvelope(val error: ErrorBody)

@Serializable
internal data class ErrorBody(
    val code: String,
    val message: String,
    val fieldErrors: Map<String, List<String>> = emptyMap(),
)

// ---------- Sign-in ----------

/** [deviceToken]: this phone's trusted-device token, sent only with the email it was issued for. Null is left out. */
@Serializable
internal data class PasswordRequest(val email: String, val password: String, val deviceToken: String? = null) {
    override fun toString() = "PasswordRequest(…)"
}

/**
 * The password was right. Usually the sign-in waits for a code: [challenge] is opaque and short-lived (10 minutes,
 * one use), kept in memory only and sent back with the code, never stored or logged.
 *
 * On a trusted phone (a [PasswordRequest.deviceToken] the server accepted) [twoFactorRequired] is false and the
 * answer carries the session itself ([token], [user]) and a renewed [deviceToken]; the old one no longer works. A
 * server without trusted devices always asks for the code.
 */
@Serializable
data class PasswordStep(
    val twoFactorRequired: Boolean = true,
    val challenge: String? = null,
    val challengeExpiresAt: String? = null,
    val methods: List<String> = emptyList(),
    val token: String? = null,
    val expiresAt: String? = null,
    val absoluteExpiresAt: String? = null,
    val user: User? = null,
    val deviceToken: String? = null,
    val deviceTrustedUntil: String? = null,
) {
    override fun toString() = "PasswordStep(twoFactorRequired=$twoFactorRequired, methods=$methods)"
}

/** [trustDevice] is sent only when true (an authenticator code only; the server ignores it on a backup code). */
@Serializable
internal data class CodeRequest(val challenge: String, val code: String, val trustDevice: Boolean? = null) {
    override fun toString() = "CodeRequest(…)"
}

/** Which code completes the sign-in. */
enum class CodeMethod(internal val path: String) {
    /** The 6 digits from an authenticator app. */
    Authenticator("totp"),

    /** One of the backup codes shown when two-step sign-in was set up. Each works once. */
    BackupCode("backup-code"),
}

/**
 * The code was accepted: a console session. [token] goes to the [com.carvolf.volfconsole.shared.auth.SessionStore]
 * only. [deviceToken] comes back only when the phone asked to be trusted and the server supports it.
 */
@Serializable
data class SignedIn(
    val token: String,
    val expiresAt: String? = null,
    val absoluteExpiresAt: String? = null,
    val user: User,
    val deviceToken: String? = null,
    val deviceTrustedUntil: String? = null,
) {
    override fun toString() = "SignedIn(user=${user.id})"
}

@Serializable
internal data class FingerprintKeyRequest(val publicKey: String)

@Serializable
internal data class FingerprintChallenge(val challenge: String)

@Serializable
internal data class FingerprintSignInRequest(val publicKey: String, val challenge: String, val signature: String)

@Serializable
data class User(val id: String, val name: String, val email: String)

/** The console admin's role and the areas they may open. Super Admins get every area. */
@Serializable
data class Platform(val role: String, val areas: List<String> = emptyList()) {
    val superAdmin: Boolean get() = role == "super_admin"
}

/** When this session ends: [expiresAt] after 30 idle minutes (pushed back with use), [absoluteExpiresAt] 12 hours after sign-in. */
@Serializable
data class SessionTimes(val expiresAt: String? = null, val absoluteExpiresAt: String? = null)

/** GET /me: the signed-in console admin. The app shows only [Platform.areas]; the server checks every call regardless. */
@Serializable
data class Me(val user: User, val platform: Platform, val session: SessionTimes? = null)

// ---------- Garages ----------

/** POST /garages/search. [query] (name, code, GSTIN or email) travels in the body, never the URL. */
@Serializable
data class GarageSearch(
    @SerialName("q") val query: String? = null,
    /** A garage status, or "archived". */
    val status: String? = null,
    val page: Int = 1,
    val limit: Int = 25,
    val withSummary: Boolean = false,
) {
    override fun toString() = "GarageSearch(status=$status, page=$page)"
}

@Serializable
data class GarageRow(
    val id: String,
    val name: String,
    val code: String,
    val status: String,
    val ownerName: String? = null,
    val city: String? = null,
    val state: String? = null,
    val planName: String? = null,
    val cycle: String? = null,
    val vehicles: Int = 0,
    val createdAt: String,
    val archivedAt: String? = null,
)

@Serializable
data class GarageStats(val total: Int = 0, val active: Int = 0, val pending: Int = 0, val inactive: Int = 0, val archived: Int = 0)

@Serializable
data class GaragePage(
    val items: List<GarageRow>,
    val page: Int,
    val limit: Int,
    val total: Int,
    val stats: GarageStats? = null,
)

@Serializable
data class GaragePlan(val id: String, val name: String? = null, val cycle: String? = null, val status: String? = null)

@Serializable
data class GarageOwner(val name: String? = null, val email: String? = null, val phone: String? = null)

@Serializable
data class GarageBranch(
    val id: String,
    val name: String,
    val code: String,
    val isPrimary: Boolean,
    val status: String? = null,
    val city: String? = null,
    val state: String? = null,
    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val pincode: String? = null,
    val phone: String? = null,
)

@Serializable
data class GarageEvent(val id: String, val action: String, val summary: String? = null, val actor: String? = null, val at: String)

/** GET /garages/{id}: one live garage. */
@Serializable
data class GarageDetail(
    val id: String,
    val name: String,
    val code: String,
    val status: String,
    val requiresApproval: Boolean = false,
    val plan: GaragePlan? = null,
    val legalName: String? = null,
    val type: String? = null,
    val gstin: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val website: String? = null,
    val createdAt: String,
    val approvedAt: String? = null,
    val owner: GarageOwner? = null,
    val branches: List<GarageBranch> = emptyList(),
    val history: List<GarageEvent> = emptyList(),
)
