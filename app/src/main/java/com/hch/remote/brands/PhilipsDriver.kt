package com.hch.remote.brands

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Philips Smart TV (JointSpace / Saphi):
 * HTTP cổng 1925 (api v1/v5/v6) hoặc dự phòng HTTPS cổng 1926 (v6).
 * Lưu ý: Philips Android TV mới hơn có thể dùng thẳng driver Android TV Remote v2 (6466).
 */
class PhilipsDriver(private val ip: String) : BrandDriver {
    override val brand = Brand.PHILIPS
    private var baseUrl: String = "http://$ip:1925/1"
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    override suspend fun connect(credential: String?): BrandResult = io {
        val candidates = listOf(
            "http://$ip:1925/1",
            "http://$ip:1925/6",
            "http://$ip:1925/5",
            "https://$ip:1926/6"
        )
        for (base in candidates) {
            val ok = runCatching {
                val req = Request.Builder().url("$base/system").get().build()
                LanHttp.client.newCall(req).execute().use { resp ->
                    resp.isSuccessful
                }
            }.getOrDefault(false)
            if (ok) {
                baseUrl = base
                return@io BrandResult.Ok()
            }
        }
        BrandResult.Fail("Không thấy Philips JointSpace (cổng 1925/1926). Nếu là Philips Android TV hãy chọn giao thức Android TV.")
    }

    override suspend fun send(key: RemoteKey): BrandResult {
        val code = KEYS[key] ?: return BrandResult.Fail("Philips không hỗ trợ phím này")
        return io {
            runCatching {
                val body = JSONObject().put("key", code).toString().toRequestBody(jsonMedia)
                val req = Request.Builder().url("$baseUrl/input/key").post(body).build()
                LanHttp.client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) BrandResult.Ok()
                    else BrandResult.Fail("HTTP ${resp.code}")
                }
            }.getOrElse {
                BrandResult.Fail(it.message ?: "Lỗi kết nối Philips")
            }
        }
    }

    override fun close() {}

    private val KEYS = mapOf(
        RemoteKey.POWER to "Standby", RemoteKey.HOME to "Home", RemoteKey.BACK to "Back",
        RemoteKey.UP to "CursorUp", RemoteKey.DOWN to "CursorDown", RemoteKey.LEFT to "CursorLeft",
        RemoteKey.RIGHT to "CursorRight", RemoteKey.OK to "Confirm", RemoteKey.MENU to "Options",
        RemoteKey.VOL_UP to "VolumeUp", RemoteKey.VOL_DOWN to "VolumeDown", RemoteKey.MUTE to "Mute",
        RemoteKey.CH_UP to "ChannelStepUp", RemoteKey.CH_DOWN to "ChannelStepDown",
        RemoteKey.PLAY_PAUSE to "PlayPause", RemoteKey.REWIND to "Rewind", RemoteKey.FORWARD to "FastForward",
        RemoteKey.N0 to "Digit0", RemoteKey.N1 to "Digit1", RemoteKey.N2 to "Digit2", RemoteKey.N3 to "Digit3",
        RemoteKey.N4 to "Digit4", RemoteKey.N5 to "Digit5", RemoteKey.N6 to "Digit6", RemoteKey.N7 to "Digit7",
        RemoteKey.N8 to "Digit8", RemoteKey.N9 to "Digit9"
    )
}
