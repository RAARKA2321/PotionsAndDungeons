package com.example.potionsanddungeons

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

internal const val PUBLIC_RELAY_ENDPOINT = "wss://potions-and-dungeons-relay.onrender.com"

internal data class ListedRoom(val code: String, val title: String, val players: Int, val capacity: Int)

internal class InternetRelay(private val endpoint: String) {
    private val host = endpoint.substringBeforeLast(':', endpoint)
    private val port = if (':' in endpoint) endpoint.substringAfterLast(':').toIntOrNull() else 8443

    suspend fun prepare() {
        if (endpoint.startsWith("wss://")) awaitWebSocketRelay(endpoint)
    }

    suspend fun listRooms(): List<ListedRoom> {
        prepare()
        return withContext(Dispatchers.IO) {
            connect(JSONObject().put("role", "list").put("protocol", PROTOCOL)).use { transport ->
                val response = read(transport)
                val rooms = response.optJSONArray("rooms")
                if (response.optString("type") != "rooms" || rooms == null) {
                    throw IOException("Server room directory unavailable")
                }
                List(rooms.length().coerceAtMost(128), rooms::optJSONObject).mapNotNull { room ->
                    val code = room?.optString("code") ?: return@mapNotNull null
                    val title = room.optString("title").take(32)
                    val players = room.optInt("players")
                    val capacity = room.optInt("capacity")
                    if (code.length == 6 && code.all { it in '0'..'9' } && title.isNotBlank() &&
                        capacity in 2..MAX_PLAYERS && players in 1 until capacity
                    ) ListedRoom(code, title, players, capacity) else null
                }
            }
        }
    }

    fun connect(request: JSONObject): RoomTransport {
        if (endpoint.startsWith("wss://")) {
            val transport = WebSocketRoomTransport(endpoint)
            return sendHandshake(transport, request)
        }
        if (host.isBlank() || port == null || port !in 1..65535) {
            throw IOException("Invalid relay address")
        }
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(host, port), 4500)
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val tls = factory.createSocket(socket, host, port, true) as SSLSocket
            tls.sslParameters = tls.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
            tls.soTimeout = 6500
            tls.startHandshake()
            return sendHandshake(SocketRoomTransport(tls), request)
        } catch (e: Exception) {
            runCatching { socket.close() }
            throw e
        }
    }

    private fun sendHandshake(transport: RoomTransport, request: JSONObject): RoomTransport {
        try {
            transport.write(request.toString())
            return transport
        } catch (e: IOException) {
            runCatching { transport.close() }
            throw e
        }
    }

    fun read(transport: RoomTransport): JSONObject = try {
        JSONObject(transport.read())
    } catch (e: JSONException) {
        throw IOException("Invalid relay response", e)
    }
}
