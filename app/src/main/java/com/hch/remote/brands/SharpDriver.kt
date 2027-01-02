package com.hch.remote.brands

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Sharp Aquos IP Control (TCP cổng 10002).
 * Lệnh chuẩn ASCII 8 ký tự + "\r": POWR, VOLM, MUTE, CHUP/CHDW, RCKY...
 * Lưu ý: Sharp Android TV đời mới dùng Android TV Remote v2 (cổng 6466).
 */
class SharpDriver(private val ip: String, private val port: Int = 10002) : BrandDriver {
    override val brand = Brand.SHARP

    private fun exchange(command: String): Result<String> = runCatching {
        Socket().use { sock ->
            sock.soTimeout = 3000
            sock.connect(InetSocketAddress(ip, port), 3000)
            val writer = OutputStreamWriter(sock.getOutputStream(), Charsets.US_ASCII)
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.US_ASCII))
            val padded = command.padEnd(8, ' ').take(8)
            writer.write("$padded\r")
            writer.flush()
            reader.readLine()?.trim().orEmpty()
        }
    }

    override suspend fun connect(credential: String?): BrandResult = io {
        val resp = exchange("POWR?")
        if (resp.isFailure) {
            val err = resp.exceptionOrNull()
            return@io BrandResult.Fail(
                "Không kết nối được Sharp Aquos cổng $port (${err?.message ?: err?.javaClass?.simpleName}). " +
                    "Bật IP Control / Aquos Remote Control trong cài đặt mạng TV (hoặc chọn Android TV 6466 nếu là Sharp Android TV)."
            )
        }
        val line = resp.getOrDefault("")
        if (line.contains("Login", true) || line.contains("Password", true)) {
            return@io BrandResult.NeedsUserAction(
                "TV Sharp đang yêu cầu tài khoản đăng nhập IP Control. Hãy tắt mật khẩu IP Control trong phần Cài đặt mạng trên TV."
            )
        }
        // Best-effort: enable standby IP power if TV supports it
        exchange("RSPW1")
        BrandResult.Ok()
    }

    override suspend fun send(key: RemoteKey): BrandResult = io {
        val result = when (key) {
            RemoteKey.POWER -> {
                val cur = exchange("POWR?").getOrNull()?.toIntOrNull()
                if (cur == 0) exchange("POWR1") else exchange("POWR0")
            }
            RemoteKey.MUTE -> exchange("MUTE2")
            RemoteKey.VOL_UP -> {
                val cur = exchange("VOLM?").getOrNull()?.toIntOrNull()
                if (cur != null && cur in 0..99) {
                    val next = (cur + 2).coerceAtMost(100)
                    exchange("VOLM${next.toString().padEnd(4, ' ')}")
                } else {
                    exchange("RCKY33")
                }
            }
            RemoteKey.VOL_DOWN -> {
                val cur = exchange("VOLM?").getOrNull()?.toIntOrNull()
                if (cur != null && cur in 0..100) {
                    val next = (cur - 2).coerceAtLeast(0)
                    exchange("VOLM${next.toString().padEnd(4, ' ')}")
                } else {
                    exchange("RCKY32")
                }
            }
            RemoteKey.CH_UP -> exchange("CHUP")
            RemoteKey.CH_DOWN -> exchange("CHDW")
            else -> {
                val rcky = RCKY_MAP[key] ?: return@io BrandResult.Fail("Sharp Aquos chưa hỗ trợ phím $key")
                exchange(rcky)
            }
        }
        result.fold(
            onSuccess = { reply ->
                if (reply.equals("ERR", ignoreCase = true)) {
                    BrandResult.Fail("Sharp Aquos từ chối lệnh (ERR) cho phím $key")
                } else {
                    BrandResult.Ok()
                }
            },
            onFailure = { BrandResult.Fail(it.message ?: "Lỗi gửi lệnh Sharp Aquos") }
        )
    }

    override fun close() {}

    companion object {
        private val RCKY_MAP = mapOf(
            RemoteKey.UP to "RCKY41",
            RemoteKey.DOWN to "RCKY42",
            RemoteKey.LEFT to "RCKY43",
            RemoteKey.RIGHT to "RCKY44",
            RemoteKey.OK to "RCKY40",
            RemoteKey.MENU to "RCKY38",
            RemoteKey.BACK to "RCKY46",
            RemoteKey.HOME to "RCKY45",
            RemoteKey.PLAY_PAUSE to "RCKY17",
            RemoteKey.REWIND to "RCKY15",
            RemoteKey.FORWARD to "RCKY18",
            RemoteKey.N0 to "RCKY0",
            RemoteKey.N1 to "RCKY1",
            RemoteKey.N2 to "RCKY2",
            RemoteKey.N3 to "RCKY3",
            RemoteKey.N4 to "RCKY4",
            RemoteKey.N5 to "RCKY5",
            RemoteKey.N6 to "RCKY6",
            RemoteKey.N7 to "RCKY7",
            RemoteKey.N8 to "RCKY8",
            RemoteKey.N9 to "RCKY9"
        )
    }
}
