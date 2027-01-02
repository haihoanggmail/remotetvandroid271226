package com.hch.remote.brands

import android.util.Base64
import com.hch.remote.data.LanUtils
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Samsung Smart TV đời cũ trước 2015 (Orsay OS / Smart Hub):
 * Giao thức TCP đóng gói trực tiếp qua cổng 55000.
 */
class SamsungLegacyDriver(private val ip: String) : BrandDriver {
    override val brand = Brand.SAMSUNG_LEGACY
    private var socket: Socket? = null
    private var output: OutputStream? = null

    private val appString = "iphone..iapp.samsung"
    private val tvAppString = "iphone.UN60D6000.iapp.samsung"

    private fun writeShortStr(out: ByteArrayOutputStream, s: String) {
        val bytes = s.toByteArray(Charsets.UTF_8)
        out.write(bytes.size and 0xFF)
        out.write((bytes.size shr 8) and 0xFF)
        out.write(bytes)
    }

    private fun buildPacket(target: String, payload: ByteArray): ByteArray {
        val frame = ByteArrayOutputStream()
        frame.write(0x00)
        writeShortStr(frame, target)
        frame.write(payload.size and 0xFF)
        frame.write((payload.size shr 8) and 0xFF)
        frame.write(payload)
        return frame.toByteArray()
    }

    private fun encodeB64(s: String): String =
        Base64.encodeToString(s.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    override suspend fun connect(credential: String?): BrandResult = io {
        runCatching {
            close()
            val s = Socket()
            s.soTimeout = 3_500
            s.connect(InetSocketAddress(ip, 55000), 3_500)
            val out = s.getOutputStream()

            val myIp = LanUtils.getPrimaryLocalIp() ?: "192.168.1.10"
            val myId = "RemoteTV-01"
            val msg = ByteArrayOutputStream().apply {
                write(0x64)
                write(0x00)
                writeShortStr(this, encodeB64(myIp))
                writeShortStr(this, encodeB64(myId))
                writeShortStr(this, encodeB64("Remote TV"))
            }.toByteArray()

            out.write(buildPacket(appString, msg))
            out.flush()

            // Đọc phản hồi ngắn nếu TV gửi về (từ chối sẽ chứa mã 0x64 0x00 0x00)
            val buf = ByteArray(256)
            val n = runCatching { s.getInputStream().read(buf) }.getOrDefault(0)
            if (n < 0) {
                s.close()
                return@runCatching BrandResult.Fail("TV Samsung Orsay đóng kết nối")
            }

            socket = s
            output = out
            BrandResult.Ok()
        }.getOrElse {
            close()
            BrandResult.Fail("Không kết nối được Samsung Orsay cổng 55000 (${it.message ?: "lỗi mạng"})")
        }
    }

    override suspend fun send(key: RemoteKey): BrandResult = io {
        val code = KEYS[key] ?: return@io BrandResult.Fail("Samsung Orsay không hỗ trợ phím này")
        val out = output ?: return@io BrandResult.Fail("Chưa kết nối")
        runCatching {
            val payload = ByteArrayOutputStream().apply {
                write(0x00)
                write(0x00)
                write(0x00)
                writeShortStr(this, encodeB64(code))
            }.toByteArray()
            out.write(buildPacket(tvAppString, payload))
            out.flush()
            BrandResult.Ok()
        }.getOrElse {
            close()
            BrandResult.Fail("Mất kết nối Samsung Orsay")
        }
    }

    override fun close() {
        runCatching { socket?.close() }
        socket = null
        output = null
    }

    private val KEYS = mapOf(
        RemoteKey.POWER to "KEY_POWEROFF", RemoteKey.HOME to "KEY_SMART_HUB", RemoteKey.BACK to "KEY_RETURN",
        RemoteKey.UP to "KEY_UP", RemoteKey.DOWN to "KEY_DOWN", RemoteKey.LEFT to "KEY_LEFT",
        RemoteKey.RIGHT to "KEY_RIGHT", RemoteKey.OK to "KEY_ENTER", RemoteKey.MENU to "KEY_MENU",
        RemoteKey.VOL_UP to "KEY_VOLUP", RemoteKey.VOL_DOWN to "KEY_VOLDOWN", RemoteKey.MUTE to "KEY_MUTE",
        RemoteKey.CH_UP to "KEY_CHUP", RemoteKey.CH_DOWN to "KEY_CHDOWN", RemoteKey.PLAY_PAUSE to "KEY_PLAY",
        RemoteKey.REWIND to "KEY_REWIND", RemoteKey.FORWARD to "KEY_FF",
        RemoteKey.N0 to "KEY_0", RemoteKey.N1 to "KEY_1", RemoteKey.N2 to "KEY_2", RemoteKey.N3 to "KEY_3",
        RemoteKey.N4 to "KEY_4", RemoteKey.N5 to "KEY_5", RemoteKey.N6 to "KEY_6", RemoteKey.N7 to "KEY_7",
        RemoteKey.N8 to "KEY_8", RemoteKey.N9 to "KEY_9"
    )
}
