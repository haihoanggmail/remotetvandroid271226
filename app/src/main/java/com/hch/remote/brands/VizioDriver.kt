package com.hch.remote.brands

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Vizio SmartCast TV: HTTPS REST API cổng 7345 (tự dự phòng 9000 cho đời cũ).
 * Sử dụng header AUTH token nếu đã ghép nối.
 */
class VizioDriver(private val ip: String) : BrandDriver {
    override val brand = Brand.VIZIO
    private var activePort: Int = 7345
    private var authToken: String = ""
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    override suspend fun connect(credential: String?): BrandResult = io {
        authToken = credential.orEmpty().trim()
        val ports = listOf(7345, 9000)
        var reachablePort: Int? = null
        var lastError = ""
        for (p in ports) {
            try {
                val reqBuilder = Request.Builder()
                    .url("https://$ip:$p/state/device/power_mode")
                    .get()
                if (authToken.isNotEmpty()) reqBuilder.header("AUTH", authToken)
                LanHttp.client.newCall(reqBuilder.build()).execute().use { res ->
                    if (res.isSuccessful) {
                        activePort = p
                        return@io BrandResult.Ok(authToken.ifEmpty { null })
                    }
                    reachablePort = p
                    lastError = "HTTP ${res.code}"
                }
            } catch (e: Exception) {
                lastError = e.message ?: e.javaClass.simpleName
            }
        }
        val detectedPort = reachablePort
        if (detectedPort != null) {
            activePort = detectedPort
            return@io BrandResult.NeedsUserAction(
                "Vizio SmartCast cổng $activePort cần mã AUTH ghép nối (trả về $lastError). Hãy ghép nối bằng ứng dụng SmartCast hoặc nhập token."
            )
        }
        BrandResult.Fail("Không kết nối được Vizio SmartCast cổng 7345/9000 ($lastError).")
    }

    override suspend fun send(key: RemoteKey): BrandResult = io {
        val (codeset, code) = KEYS[key] ?: return@io BrandResult.Fail("Vizio SmartCast chưa hỗ trợ phím $key")
        try {
            val payload = JSONObject().put(
                "KEYLIST",
                JSONArray().put(
                    JSONObject()
                        .put("CODESET", codeset)
                        .put("CODE", code)
                        .put("ACTION", "KEYPRESS")
                )
            )
            val reqBuilder = Request.Builder()
                .url("https://$ip:$activePort/key_command/")
                .put(payload.toString().toRequestBody(jsonType))
            if (authToken.isNotEmpty()) reqBuilder.header("AUTH", authToken)
            LanHttp.client.newCall(reqBuilder.build()).execute().use { res ->
                if (res.isSuccessful) BrandResult.Ok()
                else BrandResult.Fail("Vizio HTTP ${res.code}")
            }
        } catch (e: Exception) {
            BrandResult.Fail(e.message ?: "Lỗi gửi lệnh tới Vizio SmartCast")
        }
    }

    override fun close() {}

    companion object {
        private val KEYS = mapOf(
            RemoteKey.POWER to (11 to 2),
            RemoteKey.HOME to (4 to 3),
            RemoteKey.BACK to (4 to 0),
            RemoteKey.MENU to (4 to 8),
            RemoteKey.UP to (3 to 8),
            RemoteKey.DOWN to (3 to 0),
            RemoteKey.LEFT to (3 to 1),
            RemoteKey.RIGHT to (3 to 7),
            RemoteKey.OK to (3 to 2),
            RemoteKey.VOL_UP to (5 to 1),
            RemoteKey.VOL_DOWN to (5 to 0),
            RemoteKey.MUTE to (5 to 4),
            RemoteKey.CH_UP to (8 to 1),
            RemoteKey.CH_DOWN to (8 to 0),
            RemoteKey.PLAY_PAUSE to (2 to 2),
            RemoteKey.REWIND to (2 to 1),
            RemoteKey.FORWARD to (2 to 0)
        )
    }
}
