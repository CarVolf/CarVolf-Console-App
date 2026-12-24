package com.carvolf.volfconsole.shared.api

import io.ktor.client.engine.HttpClientEngine

/** The platform's HTTP engine for [ApiClient]. */
internal expect fun apiEngine(): HttpClientEngine
