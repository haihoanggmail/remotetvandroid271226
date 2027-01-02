package com.hch.remote.lock

import android.content.Context
import com.hch.remote.data.DeviceLockLogic
import com.hch.remote.data.DeviceLockRule
import com.hch.remote.data.DeviceLockStore
import com.hch.remote.data.DeviceMode
import com.hch.remote.data.LanUtils
import com.hch.remote.data.LocalDatabase
import com.hch.remote.data.TvDevice
import com.hch.remote.network.AndroidTvRemoteClient
import com.hch.remote.network.CastMediaClient
import com.hch.remote.network.LocalMediaServer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Thực thi khóa giờ theo từng TV. Gọi mỗi phút (báo thức nền) và mỗi 15 giây khi app đang mở.
 * Trong giờ khóa: chiếu ảnh thông báo lên TV (Google Cast), tùy chọn tự tắt TV Android.
 * Hết giờ khóa: gỡ thông báo.
 * Giới hạn: không thể chặn remote vật lý của TV; chỉ hiện thông báo và (tùy chọn) tắt TV.
 */
object LockEnforcer {
    private const val SHOW_INTERVAL_MS = 60_000L
    private const val NOTICE_BEFORE_OFF_MS = 8_000L
    private const val CAST_PORT = 8009

    private val busy = AtomicBoolean(false)
    private val tokens = ConcurrentHashMap<Int, String>()
    private var server: LocalMediaServer? = null

    /** False on public Play builds; true only on internal builds (-PinternalBuild=true). */
    val isFeatureEnabled: Boolean get() = com.hch.remote.BuildConfig.ENABLE_DEVICE_LOCK

    fun supports(mode: DeviceMode): Boolean = isFeatureEnabled && (mode == DeviceMode.REMOTE || mode == DeviceMode.CAST)

    suspend fun tick(context: Context) {
        if (!isFeatureEnabled) return
        val app = context.applicationContext
        val store = DeviceLockStore(app)
        if (!store.needsTick()) return
        if (!busy.compareAndSet(false, true)) return
        try {
            val rules = store.all()
            val devices = LocalDatabase(app).getDevices().associateBy { it.id }
            coroutineScope {
                for (rule in rules) {
                    val dev = devices[rule.deviceId] ?: continue
                    launch {
                        try {
                            withTimeout(30_000L) { enforce(app, store, rule, dev) }
                        } catch (_: Exception) {
                            // TV tắt / mạng lỗi: thử lại ở lượt sau.
                        }
                    }
                }
            }
        } finally {
            busy.set(false)
        }
    }

    private suspend fun enforce(app: Context, store: DeviceLockStore, rule: DeviceLockRule, dev: TvDevice) {
        if (!supports(dev.mode)) return
        val locked = DeviceLockLogic.isLockedNow(rule)
        val now = System.currentTimeMillis()

        if (!locked) {
            if (store.lockActive(dev.id)) {
                runCatching { stopNotice(dev) }
                store.setLockActive(dev.id, false)
            }
            return
        }
        store.setLockActive(dev.id, true)
        val due = now - store.lastShownAt(dev.id) >= SHOW_INTERVAL_MS

        if (dev.mode == DeviceMode.REMOTE) {
            val client = AndroidTvRemoteClient(app, dev.ip, dev.port) {}
            try {
                client.connect() // TV tắt / ngủ sâu: ném lỗi → bỏ qua lượt này, không đánh thức TV
                repeat(10) { if (client.currentSnapshot.isOn == null) delay(200L) }
                if (client.currentSnapshot.isOn == false) return
                if (due || rule.autoOff) {
                    showNotice(app, rule, dev)
                    store.setLastShownAt(dev.id, now)
                }
                if (rule.autoOff) {
                    delay(NOTICE_BEFORE_OFF_MS)
                    client.sendKey(26)
                }
            } finally {
                client.disconnect()
            }
        } else if (due) {
            showNotice(app, rule, dev)
            store.setLastShownAt(dev.id, now)
        }
    }

    @Synchronized
    private fun serverFor(app: Context): LocalMediaServer =
        server ?: LocalMediaServer(app).also { server = it }

    suspend fun showNotice(app: Context, rule: DeviceLockRule, dev: TvDevice) {
        val phoneIp = LanUtils.getPrimaryLocalIp()
            ?: throw IllegalStateException("Không tìm thấy địa chỉ Wi-Fi của điện thoại")
        val srv = serverFor(app)
        val port = srv.ensureStarted()
        val image = LockImage.render(rule.message.trim(), rule.end)
        tokens.remove(dev.id)?.let { srv.remove(it) }
        val token = srv.registerBytes(image, "image/jpeg", ".jpg")
        tokens[dev.id] = token
        CastMediaClient.castMedia(dev.ip, CAST_PORT, "http://$phoneIp:$port/media/$token", "image/jpeg", "Khóa trẻ em")
    }

    private suspend fun stopNotice(dev: TvDevice) {
        try {
            CastMediaClient.control(dev.ip, CAST_PORT, "stop")
        } finally {
            val srv = server
            tokens.remove(dev.id)?.let { srv?.remove(it) }
            if (tokens.isEmpty()) {
                srv?.stop()
                server = null
            }
        }
    }

    /** Xem thử: hiện thông báo trên TV khoảng 10 giây rồi gỡ. */
    suspend fun preview(app: Context, rule: DeviceLockRule, dev: TvDevice) {
        showNotice(app, rule, dev)
        delay(10_000L)
        runCatching { stopNotice(dev) }
    }
}
