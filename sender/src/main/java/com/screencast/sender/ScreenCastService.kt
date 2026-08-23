package com.screencast.sender

import android.app.*
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import java.io.DataOutputStream
import java.net.Socket
import java.nio.ByteBuffer

class ScreenCastService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var codec: MediaCodec? = null
    private var socket: Socket? = null
    private var out: DataOutputStream? = null
    private var running = false

    override fun onCreate() { super.onCreate(); createChannel(); startForeground(1, notification("ScreenCast yayın yapıyor")) }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val data = intent?.getParcelableExtra<Intent>("projectionData") ?: return START_NOT_STICKY
        val resultCode = intent.getIntExtra("resultCode", -1)
        val ip = intent.getStringExtra("receiverIp") ?: return START_NOT_STICKY
        Thread { startStreaming(resultCode, data, ip) }.start()
        return START_NOT_STICKY
    }

    private fun startStreaming(resultCode: Int, data: Intent, ip: String) {
        try {
            socket = Socket(ip, Protocol.STREAM_PORT).apply { tcpNoDelay = true; keepAlive = true }
            out = DataOutputStream(socket!!.getOutputStream().buffered())
            val pm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = pm.getMediaProjection(resultCode, data)
            val width = 1280; val height = 720; val dpi = resources.displayMetrics.densityDpi
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfoHelper.SURFACE)
                setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply { configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); start() }
            virtualDisplay = projection!!.createVirtualDisplay("ScreenCast", width, height, dpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, codec!!.createInputSurface(), null, null)
            running = true
            val bufferInfo = MediaCodec.BufferInfo()
            while (running) {
                val index = codec!!.dequeueOutputBuffer(bufferInfo, 10_000)
                if (index >= 0) {
                    val buffer: ByteBuffer = codec!!.getOutputBuffer(index) ?: continue
                    val bytes = ByteArray(bufferInfo.size)
                    buffer.position(bufferInfo.offset); buffer.limit(bufferInfo.offset + bufferInfo.size); buffer.get(bytes)
                    val type: Byte = if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) 0 else 1
                    Protocol.writePacket(out!!, type, bytes)
                    codec!!.releaseOutputBuffer(index, false)
                }
            }
        } catch (_: Exception) { stopSelf() }
    }

    override fun onDestroy() { running = false; try { virtualDisplay?.release(); codec?.stop(); codec?.release(); projection?.stop(); socket?.close() } catch (_: Exception) {}; super.onDestroy() }
    override fun onBind(intent: Intent?) = null

    private fun createChannel() { if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("cast", "ScreenCast", NotificationManager.IMPORTANCE_LOW)) }
    private fun notification(text: String): Notification = Notification.Builder(this, "cast").setContentTitle("ScreenCast").setContentText(text).setSmallIcon(android.R.drawable.ic_menu_view).build()
}

private object MediaCodecInfoHelper { const val SURFACE = 0x7F000789 }
