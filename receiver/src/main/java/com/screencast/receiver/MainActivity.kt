package com.screencast.receiver

import android.app.Activity
import android.os.Bundle
import android.view.SurfaceView
import android.widget.TextView
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.ServerSocket
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var surface: SurfaceView
    private lateinit var status: TextView
    private val executor = Executors.newCachedThreadPool()
    private var server: ReceiverServer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); setContentView(R.layout.activity_main)
        surface = findViewById(R.id.surface); status = findViewById(R.id.status)
        server = ReceiverServer { msg -> runOnUiThread { status.text = msg } }
        server!!.start(surface)
    }
    override fun onDestroy() { server?.stop(); super.onDestroy() }
}

class ReceiverServer(private val status: (String) -> Unit) {
    private var running = true
    private var serverThread: Thread? = null
    fun start(surface: SurfaceView) {
        serverThread = Thread {
            val udp = DatagramSocket(Protocol.DISCOVERY_PORT).apply { broadcast = true }
            val tcp = ServerSocket(Protocol.STREAM_PORT)
            Thread {
                val buf = ByteArray(256)
                while (running) try { val p = DatagramPacket(buf, buf.size); udp.receive(p); val text = String(p.data, 0, p.length); if (text == Protocol.DISCOVERY) { val name = "Android TV / TV Box"; val resp = (Protocol.RESPONSE_PREFIX + name).toByteArray(); udp.send(DatagramPacket(resp, resp.size, p.address, p.port)) } } catch (_: Exception) {}
            }.start()
            status("ScreenCast Receiver hazır\nTelefon bağlantısı bekleniyor...")
            while (running) try { val socket = tcp.accept(); status("Telefon bağlandı: ${socket.inetAddress.hostAddress}"); Thread { H264Receiver(socket, surface.holder.surface, status).run() }.start() } catch (_: Exception) {}
            udp.close(); tcp.close()
        }.also { it.start() }
    }
    fun stop() { running = false; try { serverThread?.interrupt() } catch (_: Exception) {} }
}
