package com.hch.remote.network

import android.content.Context
import com.hch.remote.brands.BrandResult
import com.hch.remote.brands.BrandSessions
import com.hch.remote.data.AppLinks
import com.hch.remote.data.ConnectionState
import com.hch.remote.data.DeviceCatalog
import com.hch.remote.data.DeviceMode
import com.hch.remote.data.LanUtils
import com.hch.remote.data.QuickPrefs
import com.hch.remote.data.TvDevice
import com.hch.remote.ir.IrBlasterManager
import com.hch.remote.ir.IrResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.ConcurrentHashMap

/**
 * Isolated per-TV session, pairing token, TLS identity, reconnect backoff, and IR fallback manager.
 *
 * Extracted from RemoteViewModel so switching TVs, dropping Wi-Fi, or renewing a DHCP IP lease
 * never blocks the UI thread or leaks state across devices.
 *
 * Each TV is keyed by stable [TvDevice.id] (cert key: "device_<id>"), NOT by mutable IP address.
 */
class TvSessionManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val irBlaster: IrBlasterManager = IrBlasterManager(context),
    private val onDeviceStateChange: (deviceId: Int, transform: (TvDevice) -> TvDevice) -> Unit,
    private val onPairingStateChange: (deviceId: Int?, secondsLeft: Int, error: String) -> Unit,
    private val onNotify: (String) -> Unit
) {
    private val brandSessions = BrandSessions(context.applicationContext)
    private val remoteClients = ConcurrentHashMap<Int, AndroidTvRemoteClient>()
    private val deviceLocks = ConcurrentHashMap<Int, Mutex>()
    private val pairingJobs = ConcurrentHashMap<Int, Job>()
    private val reconnectJobs = ConcurrentHashMap<Int, Job>()
    private val reconnectTries = ConcurrentHashMap<Int, Int>()

    private fun lockFor(id: Int): Mutex = deviceLocks.getOrPut(id) { Mutex() }

    companion object {
        fun certKeyFor(deviceId: Int): String = "device_$deviceId"
        val RECONNECT_BACKOFF_MS = longArrayOf(1500L, 4000L, 10000L, 20000L)
    }

    val hasIrEmitter: Boolean get() = irBlaster.hasIrEmitter

    fun isConnected(deviceId: Int): Boolean = remoteClients[deviceId]?.currentSnapshot?.connected == true

    fun currentIsOn(deviceId: Int): Boolean? = remoteClients[deviceId]?.currentSnapshot?.isOn

    fun activeRemoteDeviceIds(): List<Int> = remoteClients.keys.toList()

    fun disconnect(deviceId: Int) {
        reconnectJobs.remove(deviceId)?.cancel()
        remoteClients.remove(deviceId)?.disconnect()
        brandSessions.drop(deviceId)
    }

    /** Removes both live session and persisted TLS/brand credentials when a TV is deleted. */
    fun removeDeviceCompletely(deviceId: Int) {
        cancelPairing(deviceId)
        disconnect(deviceId)
        reconnectTries.remove(deviceId)
        deviceLocks.remove(deviceId)
        CertUtils.deleteIdentity(context, certKeyFor(deviceId))
    }

    /**
     * Migrates a TV session after DHCP assigned a new IP address.
     * Because TLS identity is stored under "device_<id>", the paired cert remains intact.
     */
    fun migrateDeviceIp(deviceId: Int, oldIp: String, newIp: String) {
        if (oldIp == newIp) return
        disconnect(deviceId)
        reconnectTries.remove(deviceId)
        // Ensure legacy IP-keyed cert (if any) is copied to the stable device key.
        CertUtils.loadOrCreateIdentity(context, certKeyFor(deviceId), legacyIp = oldIp)
    }

    private fun scheduleReconnect(device: TvDevice) {
        val id = device.id
        if (reconnectJobs[id]?.isActive == true) return
        val tries = reconnectTries[id] ?: 0
        if (tries >= RECONNECT_BACKOFF_MS.size) return
        reconnectJobs[id] = scope.launch {
            delay(RECONNECT_BACKOFF_MS[tries])
            reconnectTries[id] = tries + 1
            onDeviceStateChange(id) { it.copy(state = ConnectionState.RECONNECTING) }
            connect(device, force = true, silent = true)
        }
    }

    fun onAppResumed(devices: List<TvDevice>) {
        devices.filter {
            it.mode != DeviceMode.CAST &&
                LanUtils.isPrivateIpv4(it.ip) &&
                it.state != ConnectionState.CONNECTED &&
                it.state != ConnectionState.CONNECTING &&
                !it.error.startsWith("InvalidAuth")
        }.forEach { d ->
            reconnectTries.remove(d.id)
            scope.launch { connect(d, force = false, silent = true) }
        }
    }

    suspend fun connect(dev: TvDevice, force: Boolean, silent: Boolean): Boolean {
        val id = dev.id
        if (dev.mode == DeviceMode.CAST) return true
        if (!LanUtils.isPrivateIpv4(dev.ip)) {
            onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = "IP không thuộc mạng LAN riêng") }
            return false
        }
        // Kết nối tự động (mở lại app, tự nối lại, gửi phím) không được phá phiên ghép nối PIN đang chờ người dùng nhập mã.
        if (silent && pairingJobs[id]?.isActive == true) return false
        val mutex = lockFor(id)
        if (!mutex.tryLock()) {
            if (!silent) onNotify("Đang kết nối ${dev.name}, vui lòng đợi vài giây")
            return false
        }
        try {
            cancelPairing(id)
            if (!force && dev.state == ConnectionState.CONNECTED && isConnected(id)) return true
            onDeviceStateChange(id) { it.copy(state = ConnectionState.CONNECTING, error = "") }

            // 1) Modern brand drivers (Samsung Tizen, LG webOS, Roku ECP, Sony Bravia)
            BrandSessions.brandOf(dev.mode)?.let { brand ->
                brandSessions.drop(id)
                val r = brandSessions.ensure(id, dev.ip, brand)
                return if (r is BrandResult.Ok) {
                    reconnectTries.remove(id)
                    onDeviceStateChange(id) { it.copy(state = ConnectionState.CONNECTED, statusText = brand.label, error = "") }
                    if (!silent) onNotify("✓ ${dev.name}: Đã kết nối ${brand.label}")
                    true
                } else {
                    val err = when (r) {
                        is BrandResult.NeedsUserAction -> r.message
                        is BrandResult.Fail -> r.reason
                        else -> ""
                    }
                    onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = err) }
                    if (!silent) onNotify("✗ ${dev.name}: $err")
                    false
                }
            }

            // 2) TCL Legacy (TCP 4123)
            if (dev.mode == DeviceMode.TCL) {
                val (status, ms) = TclLegacyDriver.probePort(dev.ip, dev.port, 2500)
                return if (status == "MỞ") {
                    reconnectTries.remove(id)
                    onDeviceStateChange(id) { it.copy(state = ConnectionState.CONNECTED, statusText = "TCL ${ms ?: 0}ms", error = "") }
                    if (!silent) onNotify("✓ ${dev.name}: Cổng điều khiển TCL đang mở")
                    true
                } else {
                    val err = "PORT_CLOSED: Không mở được cổng ${dev.port}"
                    onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = err) }
                    if (!silent) onNotify("✗ ${dev.name}: $err")
                    false
                }
            }

            // 3) Android TV Remote v2 (TLS keyed by stable deviceId)
            disconnect(id)
            val client = AndroidTvRemoteClient(
                context = context,
                ip = dev.ip,
                controlPort = dev.port,
                pairingPort = 6467,
                certKey = certKeyFor(id)
            ) { snap ->
                onDeviceStateChange(id) { cur ->
                    cur.copy(
                        state = when {
                            snap.connected -> ConnectionState.CONNECTED
                            snap.error.startsWith("InvalidAuth") -> ConnectionState.ERROR
                            snap.error.startsWith("Mất kết nối") -> ConnectionState.OFFLINE
                            else -> cur.state
                        },
                        isOn = snap.isOn ?: cur.isOn,
                        currentApp = snap.currentApp.ifEmpty { cur.currentApp },
                        volumeLevel = if (snap.volumeMax > 0) snap.volumeLevel else cur.volumeLevel,
                        volumeMax = if (snap.volumeMax > 0) snap.volumeMax else cur.volumeMax,
                        isMuted = snap.isMuted,
                        error = snap.error
                    )
                }
                if (snap.connected) {
                    reconnectTries.remove(id)
                } else if (snap.error.startsWith("Mất kết nối")) {
                    scheduleReconnect(dev)
                }
            }
            client.connect()
            // Chờ gói tin đầu tiên từ TV: với TLS 1.3 lỗi "chưa ghép nối" chỉ lộ ra sau khi bắt tay xong,
            // nếu không kiểm tra thì app báo "đã kết nối" rồi rớt ngay.
            var waited = 0
            while (waited < 2500 && client.currentSnapshot.connected && !client.receivedAnyFrame) {
                delay(100L)
                waited += 100
            }
            if (!client.currentSnapshot.connected) {
                val raw = client.currentSnapshot.error
                client.disconnect()
                throw IllegalStateException(
                    if (raw.startsWith("InvalidAuth")) raw else raw.ifEmpty { "Mất kết nối ngay khi vừa kết nối" }
                )
            }
            remoteClients[id] = client
            onDeviceStateChange(id) { it.copy(state = ConnectionState.CONNECTED, statusText = "Remote v2", error = "") }
            if (!silent) onNotify("✓ ${dev.name}: Đã kết nối Remote v2")
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: e.javaClass.simpleName
            onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = msg) }
            if (!silent) onNotify("✗ ${dev.name}: $msg")
            return false
        } finally {
            mutex.unlock()
        }
    }

    suspend fun startPairing(dev: TvDevice) {
        val id = dev.id
        if (dev.mode != DeviceMode.REMOTE) {
            onNotify("Chỉ Android TV Remote v2 hỗ trợ ghép nối PIN")
            return
        }
        disconnect(id)
        cancelPairing(id)
        onDeviceStateChange(id) { it.copy(state = ConnectionState.CONNECTING, error = "") }
        try {
            val client = AndroidTvRemoteClient(
                context = context,
                ip = dev.ip,
                controlPort = dev.port,
                pairingPort = 6467,
                certKey = certKeyFor(id)
            ) {}
            client.startPairing()
            remoteClients[id] = client
            onDeviceStateChange(id) { it.copy(state = ConnectionState.PAIRING, pairSecondsLeft = 30, error = "") }
            onPairingStateChange(id, 30, "")
            pairingJobs[id] = scope.launch {
                for (sec in 29 downTo 0) {
                    delay(1000L)
                    onPairingStateChange(id, sec, "")
                    onDeviceStateChange(id) { it.copy(pairSecondsLeft = sec) }
                }
                cancelPairing(id)
                onDeviceStateChange(id) {
                    it.copy(state = ConnectionState.UNKNOWN, error = "Hết 30 giây chờ nhập mã. Bấm Ghép nối để lấy mã mới.")
                }
            }
        } catch (e: Exception) {
            val msg = e.message ?: e.javaClass.simpleName
            onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = msg) }
            onPairingStateChange(null, 0, msg)
            onNotify("✗ ${dev.name}: $msg")
        }
    }

    suspend fun submitPairingPin(dev: TvDevice, code: String): Boolean {
        val id = dev.id
        val client = remoteClients[id] ?: run {
            onPairingStateChange(id, 0, "Phiên ghép nối đã hết hạn")
            return false
        }
        return try {
            client.finishPairing(code)
            cancelPairing(id)
            val ok = connect(dev, force = true, silent = false)
            if (ok) onNotify("✓ Đã ghép nối và kết nối")
            ok
        } catch (e: Exception) {
            onPairingStateChange(id, 0, e.message ?: "Sai mã PIN")
            false
        }
    }

    fun cancelPairing(deviceId: Int?) {
        if (deviceId == null) return
        pairingJobs.remove(deviceId)?.cancel()
        remoteClients[deviceId]?.cancelPairing()
        onPairingStateChange(null, 0, "")
        onDeviceStateChange(deviceId) {
            if (it.state == ConnectionState.PAIRING) it.copy(state = ConnectionState.UNKNOWN, pairSecondsLeft = 0) else it
        }
    }

    /**
     * Sends a key to one TV using its isolated LAN session, with 1-shot reconnect retry
     * and optional IR blaster fallback when LAN drops on IR-equipped phones.
     */
    suspend fun sendKey(dev: TvDevice, keyName: String): Triple<String, Boolean, String> {
        val id = dev.id
        if (!LanUtils.isPrivateIpv4(dev.ip)) {
            return tryIrFallback(dev, keyName, "IP ngoài LAN")
        }

        BrandSessions.brandOf(dev.mode)?.let { brand ->
            val c = brandSessions.ensure(id, dev.ip, brand)
            if (c !is BrandResult.Ok) {
                val msg = when (c) {
                    is BrandResult.NeedsUserAction -> c.message
                    is BrandResult.Fail -> c.reason
                    else -> ""
                }
                onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = msg) }
                return tryIrFallback(dev, keyName, msg)
            }
            val r = brandSessions.send(id, keyName)
            if (r is BrandResult.Ok) {
                onDeviceStateChange(id) { it.copy(state = ConnectionState.CONNECTED, error = "") }
                return Triple(dev.name, true, "Đã gửi")
            }
            val msg = (r as? BrandResult.Fail)?.reason ?: "Lỗi"
            onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = msg) }
            return tryIrFallback(dev, keyName, msg)
        }

        val keyCode = DeviceCatalog.ANDROID_KEYS[keyName] ?: return Triple(dev.name, false, "Phím không hợp lệ")
        return try {
            when (dev.mode) {
                DeviceMode.TCL -> {
                    TclLegacyDriver.sendMappedKey(dev.ip, dev.port, keyName)
                    onDeviceStateChange(id) { it.copy(state = ConnectionState.CONNECTED, error = "") }
                    Triple(dev.name, true, "Đã gửi (TCL không báo xác nhận)")
                }
                DeviceMode.REMOTE -> {
                    if (keyName in DeviceCatalog.TCL_ONLY_KEYS && keyName !in AppLinks.KEY_LINKS) {
                        return Triple(dev.name, false, "Phím này chỉ dành cho TV TCL")
                    }
                    var client = remoteClients[id]
                    if (client == null || !client.currentSnapshot.connected) {
                        if (!connect(dev, force = true, silent = true)) {
                            return tryIrFallback(dev, keyName, dev.error.ifEmpty { "Chưa kết nối" })
                        }
                        client = remoteClients[id]
                    }
                    val appLink = AppLinks.KEY_LINKS[keyName]
                    try {
                        if (appLink != null) client!!.launchApp(appLink) else client!!.sendKey(keyCode)
                    } catch (first: Exception) {
                        if (!connect(dev, force = true, silent = true)) throw first
                        val c2 = remoteClients[id] ?: throw first
                        if (appLink != null) c2.launchApp(appLink) else c2.sendKey(keyCode)
                    }
                    Triple(dev.name, true, "Đã gửi")
                }
                else -> Triple(dev.name, false, "Thiết bị Cast chỉ phát media")
            }
        } catch (e: Exception) {
            val msg = e.message ?: e.javaClass.simpleName
            onDeviceStateChange(id) { it.copy(state = ConnectionState.ERROR, error = msg) }
            tryIrFallback(dev, keyName, msg)
        }
    }

    private fun tryIrFallback(dev: TvDevice, keyName: String, lanError: String): Triple<String, Boolean, String> {
        // Never blindly toggle POWER over IR fallback if LAN failed mid-request.
        if (keyName == "POWER" || !irBlaster.hasIrEmitter || !QuickPrefs.irFallbackEnabled(context)) {
            return Triple(dev.name, false, lanError)
        }
        return when (val ir = irBlaster.sendFallbackKey(dev.mode, keyName)) {
            is IrResult.Sent -> Triple(dev.name, true, "Đã gửi dự phòng qua hồng ngoại (${ir.brandProfile})")
            else -> Triple(dev.name, false, lanError)
        }
    }

    suspend fun sendDiscretePower(dev: TvDevice, targetOn: Boolean): Triple<String, Boolean, String> {
        if (dev.mode != DeviceMode.REMOTE) return Triple(dev.name, false, "Chỉ hỗ trợ Android TV Remote v2")
        return try {
            var client = remoteClients[dev.id]
            if (client == null || !client.currentSnapshot.connected) {
                if (!connect(dev, force = true, silent = true)) {
                    throw IllegalStateException("Lỗi kết nối")
                }
                client = remoteClients[dev.id]
            }
            val isOn = client!!.currentSnapshot.isOn
            if (isOn == null || isOn != targetOn) client.sendKey(26)
            Triple(dev.name, true, "Đã gửi")
        } catch (e: Exception) {
            Triple(dev.name, false, e.message ?: e.javaClass.simpleName)
        }
    }

    suspend fun launchApp(dev: TvDevice, appUrl: String): Triple<String, Boolean, String> {
        if (dev.mode != DeviceMode.REMOTE) return Triple(dev.name, false, "Chỉ hỗ trợ Android TV Remote v2")
        return try {
            var client = remoteClients[dev.id]
            if (client == null || !client.currentSnapshot.connected) {
                if (!connect(dev, force = true, silent = true)) {
                    throw IllegalStateException("Lỗi kết nối")
                }
                client = remoteClients[dev.id]
            }
            client!!.launchApp(AppLinks.normalize(appUrl))
            Triple(dev.name, true, "Đã gửi")
        } catch (e: Exception) {
            Triple(dev.name, false, e.message ?: e.javaClass.simpleName)
        }
    }

    suspend fun sendText(dev: TvDevice, text: String): String {
        if (dev.mode != DeviceMode.REMOTE) return "✗ ${dev.name}: Chỉ hỗ trợ Remote v2"
        return try {
            val client = remoteClients[dev.id] ?: run {
                connect(dev, force = true, silent = true)
                remoteClients[dev.id]
            } ?: throw IllegalStateException("Chưa kết nối")
            client.sendText(text)
            "✓ ${dev.name}: Đã gửi"
        } catch (e: Exception) {
            "✗ ${dev.name}: ${e.message}"
        }
    }

    suspend fun movePointer(dev: TvDevice, dx: Int, dy: Int): BrandResult {
        val brand = BrandSessions.brandOf(dev.mode)
            ?: return BrandResult.Fail("TV này không hỗ trợ con trỏ chuột qua mạng")
        val c = brandSessions.ensure(dev.id, dev.ip, brand)
        if (c !is BrandResult.Ok) return c
        return brandSessions.movePointer(dev.id, dx, dy)
    }

    suspend fun clickPointer(dev: TvDevice): BrandResult {
        val brand = BrandSessions.brandOf(dev.mode)
            ?: return BrandResult.Fail("TV này không hỗ trợ nhấn chuột qua mạng")
        val c = brandSessions.ensure(dev.id, dev.ip, brand)
        if (c !is BrandResult.Ok) return c
        return brandSessions.clickPointer(dev.id)
    }

    suspend fun sendPowerOffIfOn(deviceId: Int) {
        val client = remoteClients[deviceId] ?: return
        if (client.currentSnapshot.isOn == true) {
            runCatching { client.sendKey(26) }
        }
    }

    fun closeAll() {
        pairingJobs.values.forEach { it.cancel() }
        pairingJobs.clear()
        reconnectJobs.values.forEach { it.cancel() }
        reconnectJobs.clear()
        remoteClients.values.forEach { it.disconnect(); it.cancelPairing() }
        remoteClients.clear()
        brandSessions.closeAll()
    }
}
