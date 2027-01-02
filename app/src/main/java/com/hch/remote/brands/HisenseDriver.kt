package com.hch.remote.brands

import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

/**
 * Hisense / Toshiba VIDAA Smart TV: MQTT 3.1.1 cục bộ qua cổng 36669 (ưu tiên TLS, tự dự phòng TCP).
 * Dùng thông tin xác thực RemoteNow cục bộ (hisenseservice / multimqttservice), không cần thư viện ngoài.
 */
class HisenseDriver(private val ip: String, private val port: Int = 36669) : BrandDriver {
    override val brand = Brand.HISENSE

    private var socket: Socket? = null
    private val clientId = "hch_remote_${(System.currentTimeMillis() and 0xFFFF)}"

    @Volatile private var lastActive = 0L

    override suspend fun connect(credential: String?): BrandResult = io { connectBlocking() }

    private fun readFully(inp: java.io.InputStream, buf: ByteArray): Int {
        var n = 0
        while (n < buf.size) {
            val r = inp.read(buf, n, buf.size - n)
            if (r < 0) break
            n += r
        }
        return n
    }

    private fun connectBlocking(): BrandResult {
        close()
        val lastErrors = mutableListOf<String>()
        for (useTls in listOf(true, false)) {
            var s: Socket? = null
            try {
                s = if (useTls) openTrustAllTls(ip, port) else Socket().apply {
                    soTimeout = 4000
                    connect(InetSocketAddress(ip, port), 4000)
                }
                val out = s.getOutputStream()
                val inp = s.getInputStream()
                out.write(buildConnectPacket(clientId, "hisenseservice", "multimqttservice"))
                out.flush()
                val connAck = ByteArray(4)
                val n = readFully(inp, connAck)
                if (n >= 4 && connAck[0].toInt() == 0x20 && connAck[3].toInt() == 0x00) {
                    socket = s
                    lastActive = System.currentTimeMillis()
                    return BrandResult.Ok()
                }
                val rc = if (n >= 4) connAck[3].toInt() and 0xFF else -1
                s.close()
                lastErrors.add("${if (useTls) "TLS" else "TCP"} CONNACK rc=$rc")
                if (rc == 4 || rc == 5) {
                    return BrandResult.NeedsUserAction(
                        "TV Hisense/Toshiba VIDAA yêu cầu ghép nối. Hãy mở ứng dụng RemoteNow / bật điều khiển mạng trên TV rồi thử lại."
                    )
                }
            } catch (e: Exception) {
                runCatching { s?.close() }
                lastErrors.add("${if (useTls) "TLS" else "TCP"}: ${e.message ?: e.javaClass.simpleName}")
            }
        }
        return BrandResult.Fail(
            "Không kết nối được Hisense/Toshiba VIDAA cổng $port (${lastErrors.joinToString("; ")}). " +
                "Nếu TV chạy Android TV / Google TV, hãy chọn giao thức Android TV (6466)."
        )
    }

    override suspend fun send(key: RemoteKey): BrandResult = io {
        // MQTT KeepAlive = 60s và app không gửi PINGREQ: sau ~90s nhàn rỗi TV đã đóng kết nối nhưng ghi vào socket
        // vẫn "thành công" nên phím đầu tiên bị mất âm thầm. Kết nối lại trước khi gửi nếu nhàn rỗi quá 40 giây.
        if (socket != null && System.currentTimeMillis() - lastActive > 40_000L) {
            val r = connectBlocking()
            if (r !is BrandResult.Ok) return@io r
        }
        val payload = KEYS[key] ?: return@io BrandResult.Fail("VIDAA chưa hỗ trợ phím $key")
        val s = socket ?: return@io BrandResult.Fail("Chưa kết nối tới Hisense/Toshiba VIDAA")
        try {
            val topic = "/remoteapp/tv/remote_service/$clientId/actions/sendkey"
            val pkt = buildPublishPacket(topic, payload)
            val out = s.getOutputStream()
            out.write(pkt)
            out.flush()
            lastActive = System.currentTimeMillis()
            BrandResult.Ok()
        } catch (e: Exception) {
            close()
            BrandResult.Fail(e.message ?: "Lỗi gửi phím tới Hisense/Toshiba VIDAA")
        }
    }

    override fun close() {
        try {
            socket?.getOutputStream()?.let { out ->
                // MQTT DISCONNECT packet
                out.write(byteArrayOf(0xE0.toByte(), 0x00))
                out.flush()
            }
        } catch (_: Exception) {}
        runCatching { socket?.close() }
        socket = null
    }

    private fun openTrustAllTls(host: String, port: Int): SSLSocket {
        val trustAll = arrayOf<X509TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(c: Array<X509Certificate>, a: String) {}
            override fun checkServerTrusted(c: Array<X509Certificate>, a: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        val ctx = SSLContext.getInstance("TLS").apply { init(null, trustAll, SecureRandom()) }
        val ssl = ctx.socketFactory.createSocket() as SSLSocket
        ssl.soTimeout = 4000
        ssl.connect(InetSocketAddress(host, port), 4000)
        ssl.startHandshake()
        return ssl
    }

    private fun writeUtf8(out: ByteArrayOutputStream, s: String) {
        val b = s.toByteArray(Charsets.UTF_8)
        out.write((b.size ushr 8) and 0xFF)
        out.write(b.size and 0xFF)
        out.write(b)
    }

    private fun writeRemainingLength(out: ByteArrayOutputStream, len: Int) {
        var x = len
        do {
            var digit = x % 128
            x /= 128
            if (x > 0) digit = digit or 0x80
            out.write(digit)
        } while (x > 0)
    }

    private fun buildConnectPacket(id: String, user: String, pass: String): ByteArray {
        val varHeader = ByteArrayOutputStream().apply {
            writeUtf8(this, "MQTT")
            write(0x04) // MQTT 3.1.1
            write(0xC2) // Username + Password + CleanSession
            write(0x00); write(0x3C) // KeepAlive = 60s
        }.toByteArray()
        val payload = ByteArrayOutputStream().apply {
            writeUtf8(this, id)
            writeUtf8(this, user)
            writeUtf8(this, pass)
        }.toByteArray()
        return ByteArrayOutputStream().apply {
            write(0x10) // CONNECT
            writeRemainingLength(this, varHeader.size + payload.size)
            write(varHeader)
            write(payload)
        }.toByteArray()
    }

    private fun buildPublishPacket(topic: String, message: String): ByteArray {
        val body = ByteArrayOutputStream().apply {
            writeUtf8(this, topic)
            write(message.toByteArray(Charsets.UTF_8))
        }.toByteArray()
        return ByteArrayOutputStream().apply {
            write(0x30) // PUBLISH QoS 0
            writeRemainingLength(this, body.size)
            write(body)
        }.toByteArray()
    }

    companion object {
        private val KEYS = mapOf(
            RemoteKey.POWER to "KEY_POWER",
            RemoteKey.HOME to "KEY_HOME",
            RemoteKey.BACK to "KEY_RETURNS",
            RemoteKey.MENU to "KEY_MENU",
            RemoteKey.UP to "KEY_UP",
            RemoteKey.DOWN to "KEY_DOWN",
            RemoteKey.LEFT to "KEY_LEFT",
            RemoteKey.RIGHT to "KEY_RIGHT",
            RemoteKey.OK to "KEY_OK",
            RemoteKey.VOL_UP to "KEY_VOLUMEUP",
            RemoteKey.VOL_DOWN to "KEY_VOLUMEDOWN",
            RemoteKey.MUTE to "KEY_MUTE",
            RemoteKey.CH_UP to "KEY_CHANNELUP",
            RemoteKey.CH_DOWN to "KEY_CHANNELDOWN",
            RemoteKey.PLAY_PAUSE to "KEY_PLAY",
            RemoteKey.REWIND to "KEY_REWIND",
            RemoteKey.FORWARD to "KEY_FORWARDS",
            RemoteKey.N0 to "KEY_0", RemoteKey.N1 to "KEY_1", RemoteKey.N2 to "KEY_2",
            RemoteKey.N3 to "KEY_3", RemoteKey.N4 to "KEY_4", RemoteKey.N5 to "KEY_5",
            RemoteKey.N6 to "KEY_6", RemoteKey.N7 to "KEY_7", RemoteKey.N8 to "KEY_8", RemoteKey.N9 to "KEY_9"
        )
    }
}
