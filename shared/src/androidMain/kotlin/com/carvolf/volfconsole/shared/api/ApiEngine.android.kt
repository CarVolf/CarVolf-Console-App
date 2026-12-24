package com.carvolf.volfconsole.shared.api

import android.os.SystemClock
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.ConnectionPool
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

internal actual fun apiEngine(): HttpClientEngine = okHttpEngine()

/**
 * OkHttp that doesn't reuse a connection left idle for longer than [idleLimitMs].
 *
 * Routers and mobile networks forget idle connections without telling the phone. OkHttp keeps them for 5 minutes, so
 * the first request after a pause went into a dead one and waited out the whole 30 s timeout, and so did the
 * requests after it, which shared it. A new connection costs a fraction of a second instead.
 *
 * The pool's own timer stops while the phone sleeps, so the idle time is also checked before each request on a
 * [clock] that keeps counting. A connection can also die while the app is in use, so after a request fails or is given
 * up on, the next one starts on a new connection too. Only idle connections are closed: a request still running keeps
 * its own.
 *
 * No HTTP/2 pings: OkHttp may resend a request whose connection a ping found dead, and a resent change could be
 * saved twice.
 *
 * The same as CarVolf BMS's (its commit 76ee78f): change both together.
 */
internal fun okHttpEngine(idleLimitMs: Long = IDLE_LIMIT_MS, clock: () -> Long = SystemClock::elapsedRealtime): HttpClientEngine {
    val pool = ConnectionPool(MAX_IDLE_CONNECTIONS, idleLimitMs, TimeUnit.MILLISECONDS)
    val lastUsed = AtomicLong(clock())
    val suspect = AtomicBoolean(false)
    return OkHttp.create {
        config {
            connectionPool(pool)
            addInterceptor { chain ->
                val started = clock()
                val idle = started - lastUsed.getAndSet(started)
                if (suspect.getAndSet(false) || idle > idleLimitMs) pool.evictAll()
                try {
                    chain.proceed(chain.request())
                } catch (e: IOException) {
                    // A search replaced by the next letter is cancelled too: that says nothing about the connection,
                    // unless it had already waited a long time.
                    if (!chain.call().isCanceled() || clock() - started > SLOW_ANSWER_MS) suspect.set(true)
                    throw e
                } finally {
                    lastUsed.set(clock())
                }
            }
        }
    }
}

/** Meant to be shorter than networks usually keep an idle connection, long enough to cover one screen's requests. */
private const val IDLE_LIMIT_MS = 15_000L
private const val MAX_IDLE_CONNECTIONS = 5
/** A cancelled request that had waited this long is taken as a sign of a dead connection. */
private const val SLOW_ANSWER_MS = 5_000L
