package com.carvolf.volfconsole.shared.api

/**
 * A request that didn't succeed. [code] is the API's error code (BMS-CarVolf docs/architecture/console-mobile-api.md,
 * sections 3 and 6), or [NETWORK] / [NOT_CONNECTED] / [UNEXPECTED] when no API answer arrived. [message] is safe to
 * show. [retryAfterSeconds] comes from the Retry-After header on 429s.
 */
class ApiException(
    val status: Int,
    val code: String,
    override val message: String,
    val fieldErrors: Map<String, List<String>> = emptyMap(),
    val retryAfterSeconds: Int? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {
    val isUnauthorized: Boolean get() = status == 401

    companion object {
        const val NETWORK = "network"
        const val UNEXPECTED = "unexpected"

        /** The server answered, but not with the console app's API: a redirect or a web page (not deployed or switched off). */
        const val NOT_CONNECTED = "not_connected"

        // Sign-in (section 3).
        const val INVALID_CREDENTIALS = "invalid_credentials"
        const val INVALID_CODE = "invalid_code"
        const val CHALLENGE_EXPIRED = "challenge_expired"
        const val FINGERPRINT_REFUSED = "fingerprint_refused"
        const val MFA_LOCKED = "mfa_locked"
        const val MFA_SETUP_REQUIRED = "mfa_setup_required"
        const val PASSWORD_CHANGE_REQUIRED = "password_change_required"
        const val FORBIDDEN = "forbidden"
        const val NOT_FOUND = "not_found"
    }
}
