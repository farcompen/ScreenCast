package com.screencast.sender

import java.io.DataInputStream
import java.io.DataOutputStream

object Protocol {
    const val DISCOVERY_PORT = 37020
    const val STREAM_PORT = 37021
    const val DISCOVERY = "SCREENCAST_DISCOVER_V1"
    const val RESPONSE_PREFIX = "SCREENCAST_RECEIVER_V1|"

    fun writePacket(out: DataOutputStream, type: Byte, data: ByteArray) {
        out.writeInt(data.size + 1)
        out.writeByte(type.toInt())
        out.write(data)
        out.flush()
    }

    fun readPacket(input: DataInputStream): Pair<Byte, ByteArray> {
        val size = input.readInt()
        require(size in 1..5_000_000) { "Invalid packet size: $size" }
        val type = input.readByte()
        val data = ByteArray(size - 1)
        input.readFully(data)
        return type to data
    }
}
