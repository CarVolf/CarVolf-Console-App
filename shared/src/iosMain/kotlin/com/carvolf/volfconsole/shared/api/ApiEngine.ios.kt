package com.carvolf.volfconsole.shared.api

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin

internal actual fun apiEngine(): HttpClientEngine = Darwin.create()
