package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.api.okHttpEngine
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** A pause must not leave the next request waiting on a connection the network has silently dropped. */
class IdleConnectionTest {
    private val server = ForgetfulServer()
    private val now = AtomicLong(0)

    // A long limit in real time, so only the injected clock can expire the connection.
    private val client = HttpClient(okHttpEngine(idleLimitMs = 60_000, clock = now::get)) {
        install(HttpTimeout) {
            socketTimeoutMillis = 1_000
            requestTimeoutMillis = 1_000
        }
    }

    @AfterTest
    fun close() {
        client.close()
        server.close()
    }

    private fun get() = runBlocking { client.get("http://127.0.0.1:${server.port}/").bodyAsText() }

    @Test
    fun aRequestAfterAPauseUsesANewConnection() {
        assertEquals("ok", get())
        server.forgetConnections()
        now.addAndGet(60_001)
        assertEquals("ok", get())
        assertEquals(2, server.connections)
    }

    @Test
    fun requestsCloseTogetherShareAConnection() {
        assertEquals("ok", get())
        now.addAndGet(59_000)
        assertEquals("ok", get())
        assertEquals(1, server.connections)
    }

    /** Shows the server really does hang a reused connection, so the first test can't pass by accident. */
    @Test
    fun aForgottenConnectionHangsWhenReused() {
        assertEquals("ok", get())
        server.forgetConnections()
        assertFails { get() }
        assertEquals(1, server.connections)
    }
}

/** Answers "ok" on kept-alive connections; after [forgetConnections] the open ones stay open but never answer. */
private class ForgetfulServer {
    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val open = CopyOnWriteArrayList<Socket>()
    private val forgotten = CopyOnWriteArrayList<Socket>()
    private val accepted = AtomicInteger()
    val port get() = socket.localPort
    val connections get() = accepted.get()

    init {
        thread(isDaemon = true) {
            runCatching {
                while (true) {
                    val connection = socket.accept()
                    accepted.incrementAndGet()
                    open += connection
                    thread(isDaemon = true) { runCatching { serve(connection) } }
                }
            }
        }
    }

    private fun serve(connection: Socket) {
        val lines = connection.getInputStream().bufferedReader()
        while (true) {
            val line = lines.readLine() ?: return
            if (line.isEmpty() && connection !in forgotten) {
                connection.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\nok".toByteArray())
            }
        }
    }

    fun forgetConnections() {
        forgotten += open
    }

    fun close() {
        socket.close()
        open.forEach { it.close() }
    }
}
