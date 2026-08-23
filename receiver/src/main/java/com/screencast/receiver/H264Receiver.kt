package com.screencast.receiver

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import java.io.DataInputStream
import java.net.Socket

class H264Receiver(private val socket: Socket, private val surface: Surface, private val status: (String) -> Unit) {
    fun run() {
        var decoder: MediaCodec? = null
        try {
            val input = DataInputStream(socket.getInputStream().buffered())
            while (true) {
                val (type, data) = Protocol.readPacket(input)
                if (type.toInt() == 0) {
                    decoder?.stop(); decoder?.release()
                    val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, 1280, 720)
                    format.setByteBuffer("csd-0", java.nio.ByteBuffer.wrap(data))
                    decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply { configure(format, surface, null, 0); start() }
                    status("Yayın başladı")
                } else if (type.toInt() == 1) {
                    val d = decoder ?: continue
                    val idx = d.dequeueInputBuffer(10_000)
                    if (idx >= 0) { val buf = d.getInputBuffer(idx)!!; buf.clear(); buf.put(data); d.queueInputBuffer(idx, 0, data.size, System.nanoTime()/1000, 0) }
                    val info = MediaCodec.BufferInfo(); var out = d.dequeueOutputBuffer(info, 0)
                    while (out >= 0) { d.releaseOutputBuffer(out, true); out = d.dequeueOutputBuffer(info, 0) }
                }
            }
        } catch (e: Exception) { status("Bağlantı kesildi") } finally { try { decoder?.stop(); decoder?.release(); socket.close() } catch (_: Exception) {} }
    }
}
