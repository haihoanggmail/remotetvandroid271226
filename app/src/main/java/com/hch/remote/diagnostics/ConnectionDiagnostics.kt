package com.hch.remote.diagnostics

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.hch.remote.data.AppLang
import com.hch.remote.data.DeviceMode
import com.hch.remote.data.Strings
import com.hch.remote.data.TvDevice
import com.hch.remote.ir.IrBlasterManager
import com.hch.remote.network.CertUtils
import com.hch.remote.network.TvSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.SocketTimeoutException
import javax.net.ssl.SSLSocket

enum class DiagLevel { OK, WARN, FAIL }

data class DiagStep(val level: DiagLevel, val title: String, val detail: String = "")

/**
 * Tự kiểm tra từng lớp kết nối tới TV và nói bằng tiếng Việt chỗ nào đang hỏng:
 * mạng điện thoại -> cùng mạng với TV -> cổng dịch vụ -> ghép nối (chứng chỉ).
 */
object ConnectionDiagnostics {

    /** Các cổng cần kiểm tra theo loại TV: (số cổng, ý nghĩa). */
    fun portsFor(mode: DeviceMode, lang: AppLang): List<Pair<Int, String>> = when (mode) {
        DeviceMode.REMOTE -> listOf(
            6466 to Strings.t(lang, "điều khiển", "control"),
            6467 to Strings.t(lang, "ghép nối PIN", "PIN pairing"),
            8009 to Strings.t(lang, "Cast (phát file / chiếu màn hình)", "Cast (media / mirroring)")
        )
        DeviceMode.TCL -> listOf(4123 to Strings.t(lang, "điều khiển TCL", "TCL control"))
        DeviceMode.CAST -> listOf(8009 to "Cast")
        DeviceMode.SAMSUNG -> listOf(8002 to "Samsung (wss)", 8001 to "Samsung (ws)")
        DeviceMode.SAMSUNG_LEGACY -> listOf(55000 to "Samsung Orsay (TCP)")
        DeviceMode.LG -> listOf(3001 to "LG (wss)", 3000 to "LG (ws)")
        DeviceMode.ROKU -> listOf(8060 to "Roku")
        DeviceMode.SONY -> listOf(80 to "Sony IP Control")
        DeviceMode.PHILIPS -> listOf(1925 to "Philips (HTTP)", 1926 to "Philips (HTTPS)")
        DeviceMode.PANASONIC -> listOf(55000 to "Panasonic Viera (SOAP)")
        DeviceMode.XIAOMI -> listOf(6095 to "Xiaomi Mi TV (HTTP)")
        DeviceMode.SHARP -> listOf(10002 to "Sharp Aquos (TCP)")
        DeviceMode.HISENSE -> listOf(36669 to "Hisense / Toshiba VIDAA (MQTT)")
        DeviceMode.VIZIO -> listOf(7345 to "Vizio SmartCast (HTTPS)", 9000 to "Vizio (9000)")
        DeviceMode.KODI -> listOf(8080 to "Kodi JSON-RPC (HTTP)")
    }

    /** Hai địa chỉ IPv4 có cùng 3 số đầu (mạng /24 phổ biến ở gia đình) không? */
    fun sameSubnet24(a: String, b: String): Boolean {
        val pa = a.split("."); val pb = b.split(".")
        return pa.size == 4 && pb.size == 4 && pa.take(3) == pb.take(3)
    }

    fun probePort(ip: String, port: Int, timeoutMs: Int = 1500): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(ip, port), timeoutMs) }
        true
    } catch (_: Exception) {
        false
    }

    fun summary(steps: List<DiagStep>, lang: AppLang): String {
        steps.firstOrNull { it.level == DiagLevel.FAIL }?.let {
            return Strings.t(lang, "Vấn đề chính: ", "Main problem: ") + it.title
        }
        steps.firstOrNull { it.level == DiagLevel.WARN }?.let {
            return Strings.t(lang, "Cần lưu ý: ", "Note: ") + it.title
        }
        return Strings.t(lang, "Mọi bước kiểm tra đều ổn.", "All checks passed.")
    }

    fun asText(device: TvDevice, steps: List<DiagStep>, lang: AppLang): String = buildString {
        appendLine("${device.name} (${device.ip}:${device.port}, ${device.mode.displayLabel})")
        appendLine(summary(steps, lang))
        steps.forEach {
            val icon = when (it.level) { DiagLevel.OK -> "[OK]"; DiagLevel.WARN -> "[!]"; DiagLevel.FAIL -> "[X]" }
            appendLine("$icon ${it.title}")
            if (it.detail.isNotBlank()) appendLine("    ${it.detail}")
        }
    }

    suspend fun run(context: Context, device: TvDevice, lang: AppLang): List<DiagStep> =
        withContext(Dispatchers.IO) {
            val steps = mutableListOf<DiagStep>()
            fun t(vi: String, en: String) = Strings.t(lang, vi, en)

            // 1) Mạng của điện thoại
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val active = cm?.activeNetwork
            val caps = if (cm != null && active != null) cm.getNetworkCapabilities(active) else null
            val onLan = caps != null &&
                (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
            if (onLan) {
                steps += DiagStep(DiagLevel.OK, t("Điện thoại đang dùng Wi-Fi", "Phone is on Wi-Fi"))
            } else {
                steps += DiagStep(
                    DiagLevel.FAIL,
                    t("Điện thoại chưa kết nối Wi-Fi", "Phone is not on Wi-Fi"),
                    t("Bật Wi-Fi và nối cùng mạng với TV. Đang dùng dữ liệu di động thì không điều khiển được.",
                        "Turn on Wi-Fi and join the same network as the TV. Mobile data cannot control the TV.")
                )
            }

            // 2) Cùng mạng với TV
            val phoneIp = localIpv4()
            if (phoneIp == null) {
                steps += DiagStep(DiagLevel.WARN, t("Không đọc được IP của điện thoại", "Could not read the phone's IP"))
            } else if (sameSubnet24(phoneIp, device.ip)) {
                steps += DiagStep(DiagLevel.OK, t("Cùng mạng với TV", "Same network as the TV"), "${phoneIp} ↔ ${device.ip}")
            } else {
                steps += DiagStep(
                    DiagLevel.WARN,
                    t("Có thể điện thoại và TV khác mạng", "Phone and TV may be on different networks"),
                    t("Điện thoại $phoneIp, TV ${device.ip}. Nhà có nhiều Wi-Fi (2.4G/5G, mạng khách) thì hãy nối cả hai vào cùng một mạng. Nếu TV vừa đổi IP, hãy quét lại.",
                        "Phone $phoneIp, TV ${device.ip}. With several Wi-Fi networks (2.4G/5G, guest) join both to the same one. If the TV's IP changed, scan again.")
                )
            }

            // 3) Các cổng dịch vụ trên TV
            val ports = portsFor(device.mode, lang)
            val open = ports.associate { (p, _) -> p to probePort(device.ip, p) }
            if (open.values.none { it }) {
                steps += DiagStep(
                    DiagLevel.FAIL,
                    t("TV không phản hồi", "The TV does not respond"),
                    t("TV đang tắt hoặc ngủ sâu, TV vừa đổi địa chỉ IP (DHCP), hoặc router đang bật \"cách ly thiết bị\" (AP isolation). Hãy bật TV rồi bấm Quét LAN để tự cập nhật IP mới.",
                        "The TV is off or in deep sleep, its IP changed via DHCP, or the router has \"AP isolation\" on. Turn the TV on and tap Scan LAN to relocate its new IP.")
                )
            } else {
                ports.forEach { (p, meaning) ->
                    if (open[p] == true) {
                        steps += DiagStep(DiagLevel.OK, t("Cổng $p mở ($meaning)", "Port $p open ($meaning)"))
                    } else {
                        val critical = p == ports.first().first
                        steps += DiagStep(
                            if (critical) DiagLevel.FAIL else DiagLevel.WARN,
                            t("Cổng $p đóng ($meaning)", "Port $p closed ($meaning)"),
                            if (critical) t("TV có phản hồi nhưng dịch vụ điều khiển chưa bật. Kiểm tra cài đặt điều khiển từ xa / gỡ lỗi mạng trên TV.",
                                "The TV answers but its control service is off. Check the remote-control / network-debug settings on the TV.")
                            else ""
                        )
                    }
                }
            }

            // 4) Android TV: đã ghép nối chưa (TV có chấp nhận chứng chỉ của app không)
            if (device.mode == DeviceMode.REMOTE && open[6466] == true) {
                steps += pairingStep(context, device.id, device.ip, lang)
            }

            // 5) Khả năng hồng ngoại (IR) dự phòng
            val hasIr = IrBlasterManager(context).hasIrEmitter
            steps += if (hasIr) {
                DiagStep(
                    DiagLevel.OK,
                    t("Máy có mắt hồng ngoại (IR)", "Phone has an IR blaster"),
                    t("Có thể dùng làm kênh dự phòng khi rớt Wi-Fi (trừ nút Nguồn).",
                        "Can be used as a fallback when Wi-Fi drops (except Power toggle).")
                )
            } else {
                DiagStep(
                    DiagLevel.OK,
                    t("Máy không có mắt IR — chỉ dùng Wi-Fi/LAN", "No IR blaster — Wi-Fi/LAN only")
                )
            }
            steps
        }

    private fun pairingStep(context: Context, deviceId: Int, ip: String, lang: AppLang): DiagStep {
        val certKey = TvSessionManager.certKeyFor(deviceId)
        fun t(vi: String, en: String) = Strings.t(lang, vi, en)
        val fmt = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.US)
        val pairedAt = CertUtils.pairedAtMillis(context, certKey)
        val identity = CertUtils.loadIdentity(context, certKey, legacyIp = ip)
            ?: return DiagStep(
                DiagLevel.FAIL,
                t("Máy này chưa có chứng chỉ ghép nối với TV này", "This phone has no pairing certificate for this TV"),
                t("Mở tab Thiết bị, chọn TV, bấm PIN rồi nhập mã đang hiện trên TV.", "Open the Devices tab, pick the TV, tap PIN and enter the code shown on the TV.")
            )
        fun rejected(raw: String): DiagStep {
            val detail = if (pairedAt != null) {
                t("App đã ghép nối lúc ${fmt.format(java.util.Date(pairedAt))} nhưng TV không còn nhận ra. TV có thể đã được khôi phục cài đặt hoặc đã xóa danh sách thiết bị ghép nối. Hãy ghép nối lại bằng mã PIN.",
                    "The app paired at ${fmt.format(java.util.Date(pairedAt))} but the TV no longer recognises it (factory reset or cleared pairings?). Pair again with the PIN.")
            } else {
                t("Máy này chưa từng ghép nối thành công với TV. Mở tab Thiết bị, chọn TV, bấm PIN và nhập mã hiện trên TV.",
                    "This phone never completed pairing with the TV. Open the Devices tab, pick the TV, tap PIN and enter the code shown on the TV.")
            }
            return DiagStep(
                DiagLevel.FAIL,
                t("TV từ chối chứng chỉ của app: chưa ghép nối hoặc TV đã quên", "The TV rejects this app's certificate: not paired or forgotten"),
                detail + (if (raw.isNotBlank()) "\n(" + raw.take(140) + ")" else "")
            )
        }
        return try {
            val (ctx, _) = CertUtils.createSslContext(identity)
            val sock = ctx.socketFactory.createSocket() as SSLSocket
            sock.use {
                try { it.enabledProtocols = arrayOf("TLSv1.2") } catch (_: Exception) {}
                it.soTimeout = 2500
                it.connect(InetSocketAddress(ip, 6466), 3000)
                it.startHandshake()
                val first = try { it.inputStream.read() } catch (_: SocketTimeoutException) { -2 }
                when {
                    first >= 0 -> DiagStep(
                        DiagLevel.OK,
                        t("Đã ghép nối: TV chấp nhận điện thoại này", "Paired: the TV accepts this phone"),
                        if (pairedAt != null) t("Ghép nối lúc ${fmt.format(java.util.Date(pairedAt))}", "Paired at ${fmt.format(java.util.Date(pairedAt))}") else ""
                    )
                    first == -1 -> rejected("")
                    else -> DiagStep(
                        DiagLevel.WARN,
                        t("Kết nối được nhưng TV chưa gửi phản hồi", "Connected but the TV sent nothing yet"),
                        t("Thử lại sau vài giây. Nếu vẫn vậy, ghép nối lại bằng mã PIN.", "Retry in a few seconds. If it persists, pair again with the PIN.")
                    )
                }
            }
        } catch (e: javax.net.ssl.SSLException) {
            rejected(e.message ?: "")
        } catch (e: java.net.SocketException) {
            val m = e.message ?: ""
            if (m.contains("Broken pipe", true) || m.contains("Connection reset", true)) rejected(m)
            else DiagStep(DiagLevel.FAIL, t("Không kiểm tra được ghép nối", "Could not check pairing"), m)
        } catch (e: Exception) {
            DiagStep(DiagLevel.FAIL, t("Không kiểm tra được ghép nối", "Could not check pairing"), e.message ?: e.javaClass.simpleName)
        }
    }

    private fun localIpv4(): String? {
        var fallback: String? = null
        try {
            val list = NetworkInterface.getNetworkInterfaces()
            while (list.hasMoreElements()) {
                val ni = list.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val a = addrs.nextElement()
                    if (a is Inet4Address && a.isSiteLocalAddress) {
                        if (ni.name.startsWith("wlan") || ni.name.startsWith("eth")) return a.hostAddress
                        if (fallback == null) fallback = a.hostAddress
                    }
                }
            }
        } catch (_: Exception) {
        }
        return fallback
    }
}
