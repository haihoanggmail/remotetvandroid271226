package com.hch.remote.brands

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Kodi Media Center: JSON-RPC 2.0 HTTP cục bộ cổng 8080.
 * Bật trong Kodi: Settings -> Services -> Control -> Allow remote control via HTTP.
 */
class KodiDriver(private val ip: String, private val port: Int = 8080) : BrandDriver {
    override val brand = Brand.KODI
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun rpc(method: String, params: JSONObject? = null): Result<String> = runCatching {
        val body = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", method)
        if (params != null) body.put("params", params)
        val req = Request.Builder()
            .url("http://$ip:$port/jsonrpc")
            .post(body.toString().toRequestBody(jsonType))
            .build()
        LanHttp.client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("Kodi HTTP ${res.code}")
            res.body?.string().orEmpty()
        }
    }

    override suspend fun connect(credential: String?): BrandResult = io {
        rpc("JSONRPC.Ping").fold(
            onSuccess = { BrandResult.Ok() },
            onFailure = {
                BrandResult.Fail(
                    "Không kết nối được Kodi cổng $port (${it.message ?: it.javaClass.simpleName}). " +
                        "Bật Allow remote control via HTTP trong cài đặt Kodi."
                )
            }
        )
    }

    override suspend fun send(key: RemoteKey): BrandResult = io {
        val res = when (key) {
            RemoteKey.HOME -> rpc("Input.Home")
            RemoteKey.BACK -> rpc("Input.Back")
            RemoteKey.UP -> rpc("Input.Up")
            RemoteKey.DOWN -> rpc("Input.Down")
            RemoteKey.LEFT -> rpc("Input.Left")
            RemoteKey.RIGHT -> rpc("Input.Right")
            RemoteKey.OK -> rpc("Input.Select")
            RemoteKey.MENU -> rpc("Input.ContextMenu")
            RemoteKey.VOL_UP -> rpc("Application.SetVolume", JSONObject().put("volume", "increment"))
            RemoteKey.VOL_DOWN -> rpc("Application.SetVolume", JSONObject().put("volume", "decrement"))
            RemoteKey.MUTE -> rpc("Application.SetMute", JSONObject().put("mute", "toggle"))
            RemoteKey.CH_UP -> rpc("Input.ExecuteAction", JSONObject().put("action", "pageup"))
            RemoteKey.CH_DOWN -> rpc("Input.ExecuteAction", JSONObject().put("action", "pagedown"))
            RemoteKey.PLAY_PAUSE -> rpc("Player.PlayPause", JSONObject().put("playerid", 1))
            RemoteKey.REWIND -> rpc("Input.ExecuteAction", JSONObject().put("action", "rewind"))
            RemoteKey.FORWARD -> rpc("Input.ExecuteAction", JSONObject().put("action", "fastforward"))
            RemoteKey.POWER -> rpc("System.Shutdown")
            RemoteKey.N0, RemoteKey.N1, RemoteKey.N2, RemoteKey.N3, RemoteKey.N4,
            RemoteKey.N5, RemoteKey.N6, RemoteKey.N7, RemoteKey.N8, RemoteKey.N9 -> {
                val digit = key.name.removePrefix("N")
                rpc("Input.ExecuteAction", JSONObject().put("action", "number$digit"))
            }
        }
        res.fold(
            onSuccess = { BrandResult.Ok() },
            onFailure = { BrandResult.Fail(it.message ?: "Lỗi gửi lệnh tới Kodi") }
        )
    }

    override fun close() {}
}
