package com.carvolf.volfconsole.shared.api

/**
 * Where the app talks to. The Android app builds this from BuildConfig (androidApp/build.gradle.kts).
 *
 * @property baseUrl the console app's origin, e.g. https://volfconsole.carvolf.com, with no trailing slash.
 * @property vercelBypass the staging Protection Bypass secret; debug builds only, empty otherwise.
 */
data class ApiConfig(
    val baseUrl: String,
    val vercelBypass: String = "",
    val userAgent: String = "CarVolfMobile",
)
