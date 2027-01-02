package com.hch.remote.brands

import okhttp3.Request
import org.json.JSONObject

/**
 * Xiaomi Mi TV / Redmi TV (MIUI TV / PatchWall nội địa): HTTP cục bộ cổng 6095.
 * Kiểm tra trạng thái qua /request?action=isalive, gửi phím qua /controller?action=keyevent&keycode=...
 * Lưu ý: Xiaomi TV bản quốc tế (Android TV / Mi Box / Mi TV Stick) dùng Android TV Remote v2 (cổng 6466).
 */
class XiaomiDriver(private val ip: String, private val port: Int = 6095) : BrandDriver {
    override val brand = Brand.XIAOMI

    override suspend fun connect(credential: String?): BrandResult = io {
        try {
            val req = Request.Builder()
                .url("http://$ip:$port/request?action=isalive")
                .get()
                .build()
            LanHttp.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@io BrandResult.Fail("Xiaomi Mi TV trả mã HTTP ${res.code} tại cổng $port")
                }
                val body = res.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@io BrandResult.Fail("Không nhận được phản hồi từ Xiaomi Mi TV cổng $port")
                }
                val json = runCatching { JSONObject(body) }.getOrNull()
                if (json != null && json.optInt("status", 0) != 0 && !body.contains("success", true)) {
                    return@io BrandResult.Fail("Xiaomi Mi TV báo lỗi: ${json.optString("msg", body.take(80))}")
                }
                BrandResult.Ok()
            }
        } catch (e: Exception) {
            BrandResult.Fail(
                "Không kết nối được Xiaomi Mi TV cổng $port (${e.message ?: e.javaClass.simpleName}). " +
                    "Với Xiaomi Android TV / Mi Box / Mi TV Stick, hãy chọn giao thức Android TV (6466)."
            )
        }
    }

    override suspend fun send(key: RemoteKey): BrandResult = io {
        val code = KEYS[key] ?: return@io BrandResult.Fail("Xiaomi Mi TV (6095) chưa hỗ trợ phím $key")
        try {
            val req = Request.Builder()
                .url("http://$ip:$port/controller?action=keyevent&keycode=$code")
                .get()
                .build()
            LanHttp.client.newCall(req).execute().use { res ->
                if (res.isSuccessful) BrandResult.Ok()
                else BrandResult.Fail("Xiaomi HTTP ${res.code}")
            }
        } catch (e: Exception) {
            BrandResult.Fail(e.message ?: "Lỗi gửi lệnh tới Xiaomi Mi TV")
        }
    }

    override fun close() {}

    companion object {
        private val KEYS = mapOf(
            RemoteKey.POWER to "power",
            RemoteKey.HOME to "home",
            RemoteKey.BACK to "back",
            RemoteKey.MENU to "menu",
            RemoteKey.UP to "up",
            RemoteKey.DOWN to "down",
            RemoteKey.LEFT to "left",
            RemoteKey.RIGHT to "right",
            RemoteKey.OK to "enter",
            RemoteKey.VOL_UP to "volumeup",
            RemoteKey.VOL_DOWN to "volumedown",
            RemoteKey.MUTE to "mute",
            RemoteKey.CH_UP to "channelup",
            RemoteKey.CH_DOWN to "channeldown",
            RemoteKey.PLAY_PAUSE to "playpause",
            RemoteKey.REWIND to "rewind",
            RemoteKey.FORWARD to "fastforward",
            RemoteKey.N0 to "0", RemoteKey.N1 to "1", RemoteKey.N2 to "2",
            RemoteKey.N3 to "3", RemoteKey.N4 to "4", RemoteKey.N5 to "5",
            RemoteKey.N6 to "6", RemoteKey.N7 to "7", RemoteKey.N8 to "8", RemoteKey.N9 to "9"
        )
    }
}
