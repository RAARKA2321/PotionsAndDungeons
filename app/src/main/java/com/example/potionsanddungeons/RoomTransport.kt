package com.example.potionsanddungeons

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket

internal interface RoomTransport : Closeable {
    var timeoutMillis: Int
    val isClosed: Boolean
    fun read(): String
    fun write(message: String)
}

internal class SocketRoomTransport(private val socket: Socket) : RoomTransport {
    private val input by lazy { DataInputStream(BufferedInputStream(socket.getInputStream())) }
    private val output by lazy { DataOutputStream(BufferedOutputStream(socket.getOutputStream())) }

    override var timeoutMillis: Int
        get() = socket.soTimeout
        set(value) {
            socket.soTimeout = value
            socket.tcpNoDelay = true
        }

    override val isClosed: Boolean get() = socket.isClosed
    override fun read(): String = readLanFrame(input)
    override fun write(message: String) = writeLanFrame(output, message)
    override fun close() = socket.close()
}
