package com.carvolf.volfconsole.shared.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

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

@Serializable
data class SignInRequest(val email: String, val password: String)

@Serializable
data class SignInResponse(val token: String, val expiresAt: String? = null, val user: User)

@Serializable
data class User(val id: String, val name: String, val email: String)

/**
 * GET /api/v1/me on the console: the signed-in platform admin. [role] is their console role (for example
 * "super_admin"); the server decides what each role may do, the app only shows it.
 */
@Serializable
data class Me(val user: User, val role: String? = null)
