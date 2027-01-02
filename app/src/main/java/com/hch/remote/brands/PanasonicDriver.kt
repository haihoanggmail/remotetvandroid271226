package com.hch.remote.brands

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Panasonic Viera Smart TV:
 * Điều khiển qua UPnP/SOAP HTTP cổng 55000 (không cần ghép nối PIN).
 */
class PanasonicDriver(private val ip: String) : BrandDriver {
    override val brand = Brand.PANASONIC
    private val xmlMedia = "text/xml; charset=\"utf-8\"".toMediaType()
    private val controlUrl = "http://$ip:55000/nrc/control_0"

    override suspend fun connect(credential: String?): BrandResult = io {
        runCatching {
            val req = Request.Builder().url("http://$ip:55000/nrc/ddd.xml").get().build()
            LanHttp.client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.contains("Panasonic", ignoreCase = true) ||
                        body.contains("p00NetworkControl", ignoreCase = true)
                    ) {
                        BrandResult.Ok()
                    } else {
                        BrandResult.Fail("Thiết bị cổng 55000 không phải Panasonic Viera")
                    }
                } else {
                    BrandResult.Fail("HTTP ${resp.code}")
                }
            }
        }.getOrElse {
            BrandResult.Fail("Không thấy Panasonic Viera cổng 55000 (bật TV Remote trong Cài đặt mạng TV)")
        }
    }

    override suspend fun send(key: RemoteKey): BrandResult {
        val code = KEYS[key] ?: return BrandResult.Fail("Panasonic không hỗ trợ phím này")
        val soap = """<?xml version="1.0" encoding="utf-8"?>
<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
  <s:Body>
    <u:X_SendKey xmlns:u="urn:panasonic-com:service:p00NetworkControl:1">
      <X_KeyEvent>$code</X_KeyEvent>
    </u:X_SendKey>
  </s:Body>
</s:Envelope>"""
        return io {
            runCatching {
                val req = Request.Builder()
                    .url(controlUrl)
                    .header("SOAPACTION", "\"urn:panasonic-com:service:p00NetworkControl:1#X_SendKey\"")
                    .post(soap.toRequestBody(xmlMedia))
                    .build()
                LanHttp.client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) BrandResult.Ok()
                    else BrandResult.Fail("HTTP ${resp.code}")
                }
            }.getOrElse {
                BrandResult.Fail(it.message ?: "Lỗi kết nối Panasonic")
            }
        }
    }

    override fun close() {}

    private val KEYS = mapOf(
        RemoteKey.POWER to "NRC_POWER-ONOFF", RemoteKey.HOME to "NRC_HOME-ONOFF", RemoteKey.BACK to "NRC_RETURN-ONOFF",
        RemoteKey.UP to "NRC_UP-ONOFF", RemoteKey.DOWN to "NRC_DOWN-ONOFF", RemoteKey.LEFT to "NRC_LEFT-ONOFF",
        RemoteKey.RIGHT to "NRC_RIGHT-ONOFF", RemoteKey.OK to "NRC_ENTER-ONOFF", RemoteKey.MENU to "NRC_MENU-ONOFF",
        RemoteKey.VOL_UP to "NRC_VOLUP-ONOFF", RemoteKey.VOL_DOWN to "NRC_VOLDOWN-ONOFF", RemoteKey.MUTE to "NRC_MUTE-ONOFF",
        RemoteKey.CH_UP to "NRC_CH_UP-ONOFF", RemoteKey.CH_DOWN to "NRC_CH_DOWN-ONOFF",
        RemoteKey.PLAY_PAUSE to "NRC_PLAY-ONOFF", RemoteKey.REWIND to "NRC_REW-ONOFF", RemoteKey.FORWARD to "NRC_FF-ONOFF",
        RemoteKey.N0 to "NRC_D0-ONOFF", RemoteKey.N1 to "NRC_D1-ONOFF", RemoteKey.N2 to "NRC_D2-ONOFF",
        RemoteKey.N3 to "NRC_D3-ONOFF", RemoteKey.N4 to "NRC_D4-ONOFF", RemoteKey.N5 to "NRC_D5-ONOFF",
        RemoteKey.N6 to "NRC_D6-ONOFF", RemoteKey.N7 to "NRC_D7-ONOFF", RemoteKey.N8 to "NRC_D8-ONOFF",
        RemoteKey.N9 to "NRC_D9-ONOFF"
    )
}
