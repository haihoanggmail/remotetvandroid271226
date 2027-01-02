package com.hch.remote.brands

import android.util.Base64
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

/** Samsung Tizen: WebSocket wss://ip:8002 (tự dự phòng ws://ip:8001 cho Tizen đời 2015–2016). Lần đầu TV hiện popup "Cho phép", trả về token để lưu. */
class SamsungDriver(private val ip: String) : BrandDriver {
    override val brand = Brand.SAMSUNG
    private var ws: WebSocket? = null

    override suspend fun connect(credential: String?): BrandResult {
        val name = Base64.encodeToString("RemoteTV".toByteArray(), Base64.NO_WRAP)
        val tokenPart = if (credential.isNullOrBlank()) "" else "&token=$credential"
        val urls = listOf(
            "wss://$ip:8002/api/v2/channels/samsung.remote.control?name=$name$tokenPart",
            "ws://$ip:8001/api/v2/channels/samsung.remote.control?name=$name$tokenPart"
        )
        var lastError = "Không kết nối được"
        for (url in urls) {
            val (result, isNetworkFailure) = tryConnect(url, credential)
            if (result !is BrandResult.Fail) return result
            lastError = result.reason
            // Nếu TV đã nhận kết nối và chủ động từ chối thì không thử tiếp cổng còn lại
            if (!isNetworkFailure) return result
        }
        return BrandResult.Fail(
            "Không kết nối được Samsung Tizen cổng 8002/8001 ($lastError). Bật Điều khiển thiết bị ngoài trên TV hoặc thử mục Samsung Orsay (cổng 55000) cho TV trước 2015."
        )
    }

    private suspend fun tryConnect(url: String, credential: String?): Pair<BrandResult, Boolean> {
        val ready = CompletableDeferred<Pair<BrandResult, Boolean>>()
        val socket = LanHttp.client.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                val j = runCatching { JSONObject(text) }.getOrNull() ?: return
                when (j.optString("event")) {
                    "ms.channel.connect" -> {
                        val token = j.optJSONObject("data")?.optString("token")?.ifBlank { null } ?: credential
                        ready.complete(BrandResult.Ok(token) to false)
                    }
                    "ms.channel.unauthorized" ->
                        ready.complete(BrandResult.Fail("TV từ chối quyền điều khiển (hãy chọn Cho phép trên TV)") to false)
                    "ms.channel.timeOut", "ms.error" ->
                        ready.complete(BrandResult.Fail("TV từ chối hoặc hết thời gian chờ") to false)
                }
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                ready.complete(BrandResult.Fail(t.message ?: "Không kết nối được") to true)
            }
        })
        // Cho người dùng 30 giây bấm "Cho phép" trên TV.
        val res = withTimeoutOrNull(30_000) { ready.await() }
            ?: (BrandResult.NeedsUserAction("Hãy bấm Cho phép trên màn hình TV") to false)
        if (res.first is BrandResult.Ok) {
            ws = socket
        } else {
            socket.close(1000, null)
        }
        return res
    }

    override suspend fun send(key: RemoteKey): BrandResult {
        val s = ws ?: return BrandResult.Fail("Chưa kết nối")
        val code = KEYS[key] ?: return BrandResult.Fail("Samsung không hỗ trợ phím này")
        val msg = JSONObject().put("method", "ms.remote.control").put(
            "params", JSONObject().put("Cmd", "Click").put("DataOfCmd", code)
                .put("Option", "false").put("TypeOfRemote", "SendRemoteKey")
        )
        return if (s.send(msg.toString())) BrandResult.Ok() else BrandResult.Fail("Mất kết nối")
    }

    override fun close() { ws?.close(1000, null); ws = null }

    private val KEYS = mapOf(
        RemoteKey.POWER to "KEY_POWER", RemoteKey.HOME to "KEY_HOME", RemoteKey.BACK to "KEY_RETURN",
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
