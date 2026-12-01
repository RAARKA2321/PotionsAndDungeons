package com.example.potionsanddungeons

import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URISyntaxException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val HANDSHAKE_TIMEOUT_MS = 6500
private const val STARTUP_TIMEOUT_MS = 85_000L
private val relayHttpClient = OkHttpClient.Builder()
    .connectTimeout(HANDSHAKE_TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)
    .pingInterval(20, TimeUnit.SECONDS)
    .followRedirects(false)
    .build()

private fun relayHost(endpoint: String): String {
    val uri = try {
        URI(endpoint)
    } catch (e: URISyntaxException) {
        throw IOException("Invalid relay address", e)
    }
    if (uri.scheme != "wss" || uri.host.isNullOrBlank() || uri.userInfo != null ||
        uri.query != null || uri.fragment != null || uri.path !in listOf("", "/", "/relay") ||
        (uri.port != -1 && uri.port !in 1..65535)
    ) throw IOException("Invalid relay address")
    return uri.rawAuthority
}

private class RelayUpgradeException(val status: Int, cause: Throwable) : IOException("Relay returned HTTP $status", cause)

internal suspend fun openWebSocketRelay(endpoint: String, waitForStartup: Boolean): RoomTransport {
    val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(STARTUP_TIMEOUT_MS)
    while (true) {
        try {
            return WebSocketRoomTransport(endpoint)
        } catch (error: IOException) {
            val starting = error is SocketTimeoutException || error.cause is SocketTimeoutException ||
                (error is RelayUpgradeException && error.status in 502..504)
            val remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
            if (!waitForStartup || !starting || remaining <= HANDSHAKE_TIMEOUT_MS) throw error
            delay(minOf(1500L, remaining - HANDSHAKE_TIMEOUT_MS))
        }
    }
}

internal class WebSocketRoomTransport(endpoint: String) : WebSocketListener(), RoomTransport {
    private val messages = ArrayBlockingQueue<String>(16)
    private val opened = CountDownLatch(1)
    private val closed = AtomicBoolean()
    private val socket: WebSocket
    @Volatile private var failure: IOException? = null
    @Volatile override var timeoutMillis = HANDSHAKE_TIMEOUT_MS

    init {
        val request = Request.Builder().url("wss://${relayHost(endpoint)}/relay").build()
        socket = relayHttpClient.newWebSocket(request, this)
        try {
            if (!opened.await(HANDSHAKE_TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)) {
                throw SocketTimeoutException("Timed out opening the relay connection")
            }
            if (isClosed) throw failure ?: EOFException("Relay connection closed")
        } catch (e: InterruptedException) {
            close()
            Thread.currentThread().interrupt()
            throw IOException("Opening the relay connection was interrupted", e)
        } catch (e: IOException) {
            close()
            throw e
        }
    }

    override val isClosed: Boolean get() = closed.get()

    override fun onOpen(webSocket: WebSocket, response: Response) = opened.countDown()

    override fun onMessage(webSocket: WebSocket, text: String) {
        if (text.isEmpty() || text.length > MAX_FRAME || text.toByteArray(Charsets.UTF_8).size > MAX_FRAME ||
            !messages.offer(text)
        ) {
            finish(IOException("Invalid or excessive relay messages"))
            webSocket.cancel()
        }
    }

    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        webSocket.close(code, null)
        finish()
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        finish(if (response != null) RelayUpgradeException(response.code, t) else IOException("Relay connection failed", t))
    }

    override fun read(): String {
        if (isClosed && messages.isEmpty()) throw failure ?: EOFException("Relay connection closed")
        val message = try {
            messages.poll(timeoutMillis.toLong(), TimeUnit.MILLISECONDS)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Reading from the relay was interrupted", e)
        } ?: throw SocketTimeoutException("Timed out waiting for the relay")
        if (message.isEmpty()) throw failure ?: EOFException("Relay connection closed")
        return message
    }

    override fun write(message: String) {
        if (isClosed || !socket.send(message)) throw IOException("Could not send a relay message")
    }

    override fun close() {
        finish()
        socket.cancel()
    }

    private fun finish(error: IOException? = null) {
        if (closed.compareAndSet(false, true)) {
            failure = error
            messages.offer("")
            opened.countDown()
        }
    }
}
