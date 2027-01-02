package com.hch.remote

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hch.remote.data.AppLang
import com.hch.remote.data.AppLinks
import com.hch.remote.data.SendStatus
import com.hch.remote.data.ShareParser
import com.hch.remote.data.AppPreferences
import com.hch.remote.data.AppShortcut
import com.hch.remote.data.CastQueueItem
import com.hch.remote.data.ConnectionState
import com.hch.remote.data.DeviceCatalog
import com.hch.remote.data.DeviceGroup
import com.hch.remote.brands.BrandResult
import com.hch.remote.brands.BrandSessions
import com.hch.remote.data.DeviceMode
import com.hch.remote.data.DiscoveredDevice
import com.hch.remote.data.FavoriteChannel
import com.hch.remote.data.LanUtils
import com.hch.remote.data.LocalDatabase
import com.hch.remote.data.LogEntry
import com.hch.remote.data.ParentalLockState
import com.hch.remote.data.RemoteLayout
import com.hch.remote.data.RemoteSkin
import com.hch.remote.data.ScanReport
import com.hch.remote.data.SceneAction
import com.hch.remote.data.ScheduleEntry
import com.hch.remote.data.Strings
import com.hch.remote.data.TclDiagnosticReport
import com.hch.remote.data.TclKeyStatus
import com.hch.remote.data.ThemeMode
import com.hch.remote.data.TvDevice
import com.hch.remote.network.AndroidTvRemoteClient
import com.hch.remote.network.CachedDeviceFingerprint
import com.hch.remote.network.CastForegroundService
import com.hch.remote.network.CastMediaClient
import com.hch.remote.network.DiscoveryCache
import com.hch.remote.network.LanDiscoveryEngine
import com.hch.remote.network.LocalMediaServer
import com.hch.remote.network.TclLegacyDriver
import com.hch.remote.network.TvSessionManager
import com.hch.remote.scheduling.ScheduleAlarmHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class MainUiState(
    val prefs: AppPreferences = AppPreferences(),
    val devices: List<TvDevice> = emptyList(),
    val groups: List<DeviceGroup> = emptyList(),
    val shortcuts: List<AppShortcut> = emptyList(),
    val schedules: List<ScheduleEntry> = emptyList(),
    val channels: List<FavoriteChannel> = emptyList(),
    val scenes: List<SceneAction> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val parentalLock: ParentalLockState = ParentalLockState(),
    val groupMode: Boolean = false,
    val remoteOnlyMode: Boolean = false,
    val irSending: Boolean = false,
    val sendStatus: SendStatus = SendStatus.IDLE,
    val lastStatusText: String = "",
    val lastStatusViaIr: Boolean = false,
    val toastMessage: String = "",
    // Pairing
    val pairingDeviceId: Int? = null,
    val pairingSecondsLeft: Int = 0,
    val pairingError: String = "",
    // Sleep timers (deviceId -> remaining seconds)
    val sleepTimersSeconds: Map<Int, Int> = emptyMap(),
    // Discovery
    val isScanning: Boolean = false,
    val scanStatus: String = "",
    val scanPartialDevices: List<DiscoveredDevice> = emptyList(),
    val lastScanReport: ScanReport? = null,
    val localNetworks: List<String> = emptyList(),
    val suggestedRanges: List<String> = emptyList(),
    val primaryLocalIp: String = "",
    // Cast Queue & Screen Mirroring status
    val castQueue: List<CastQueueItem> = emptyList(),
    val currentCastItemId: String? = null,
    val castMessage: String = "",
    val isScreenMirroring: Boolean = false,
    val mirrorDisplayName: String = "",
    val castAppName: String = "",
    // TCL Lab
    val tclSelectedDeviceId: Int? = null,
    val tclKeyStatuses: List<TclKeyStatus> = emptyList(),
    val tclDiagReport: TclDiagnosticReport? = null,
    val tclLabOutput: String = "",
    val tclDiagBusy: Boolean = false
) {
    val isAnyCasting: Boolean
        get() = isScreenMirroring || currentCastItemId != null || castAppName.isNotBlank()

    val activeCastLabel: String
        get() = when {
            mirrorDisplayName.isNotBlank() -> mirrorDisplayName
            castAppName.isNotBlank() -> castAppName
            currentCastItemId != null -> castQueue.firstOrNull { it.id == currentCastItemId }?.name.orEmpty()
            else -> ""
        }
}

class RemoteViewModel(application: Application) : AndroidViewModel(application) {
    private val db = LocalDatabase(application)
    private val discovery = LanDiscoveryEngine(application)
    private val discoveryCache = DiscoveryCache(application)
    private val mediaServer = LocalMediaServer(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val sessionManager = TvSessionManager(
        context = application,
        scope = viewModelScope,
        onDeviceStateChange = { id, transform -> updateDeviceInState(id, transform) },
        onPairingStateChange = { devId, sec, err ->
            _uiState.update { it.copy(pairingDeviceId = devId, pairingSecondsLeft = sec, pairingError = err) }
        },
        onNotify = { showToast(it) }
    )

    private val sleepJobs = ConcurrentHashMap<Int, Job>()
    private val sleepDeadlines = ConcurrentHashMap<Int, Long>()
    private var toastJob: Job? = null
    private var castQueueJob: Job? = null
    private var scanJob: Job? = null

    init {
        loadInitialData()
        registerMirrorListener()
        startBackgroundLoops()
        connectSavedDevicesOnce()
        ScheduleAlarmHelper.scheduleNextAlarm(getApplication())
    }

    private var mirrorDisplayListener: android.hardware.display.DisplayManager.DisplayListener? = null

    private fun registerMirrorListener() {
        mirrorDisplayListener = com.hch.remote.mirror.ScreenMirror.registerListener(getApplication()) { status ->
            _uiState.update {
                it.copy(
                    isScreenMirroring = status.isMirroring,
                    mirrorDisplayName = status.displayName
                )
            }
        }
    }

    fun refreshMirrorStatus() {
        val status = com.hch.remote.mirror.ScreenMirror.detectMirrorDisplay(getApplication())
        _uiState.update {
            it.copy(
                isScreenMirroring = status.isMirroring,
                mirrorDisplayName = status.displayName
            )
        }
        viewModelScope.launch { pollActiveCastAppOnce() }
    }

    private suspend fun pollActiveCastAppOnce() {
        val state = _uiState.value
        val targets = state.devices.filter {
            it.id in state.prefs.selectedIds &&
                LanUtils.isPrivateIpv4(it.ip) &&
                (it.mode == DeviceMode.CAST || it.mode == DeviceMode.REMOTE || it.state == ConnectionState.CONNECTED)
        }
        if (targets.isEmpty()) {
            if (state.castAppName.isNotEmpty()) _uiState.update { it.copy(castAppName = "") }
            return
        }
        var found = ""
        for (dev in targets) {
            val name = CastMediaClient.getActiveAppName(dev.ip, 8009)
            if (!name.isNullOrBlank()) {
                found = name
                break
            }
        }
        if (found != _uiState.value.castAppName) {
            _uiState.update { it.copy(castAppName = found) }
        }
    }

    private fun loadInitialData() {
        val prefs = db.loadPreferences()
        val devices = db.getDevices().map { d ->
            if (!LanUtils.isPrivateIpv4(d.ip)) {
                d.copy(state = ConnectionState.ERROR, error = "IP không thuộc mạng LAN riêng. Hãy sửa IP.")
            } else d
        }
        val validSel = prefs.selectedIds.filter { id -> devices.any { it.id == id } }
            .ifEmpty { devices.firstOrNull()?.let { listOf(it.id) }.orEmpty() }
        val localInfo = LanUtils.detectLocalNetworks()
        val localNets = localInfo.ranges.map { it.cidrString }
        val suggested = listOf("192.168.0.0/24", "192.168.1.0/24").filter { s ->
            localNets.none { it == s }
        }
        val tclFirst = devices.firstOrNull { it.mode == DeviceMode.TCL }?.id

        _uiState.update {
            it.copy(
                prefs = prefs.copy(selectedIds = validSel),
                devices = devices,
                groups = db.getGroups(),
                shortcuts = db.getShortcuts(),
                schedules = db.getSchedules(),
                channels = db.getChannels(),
                scenes = db.getScenes(),
                logs = db.getLogs(100),
                parentalLock = db.getParentalLockState(),
                groupMode = validSel.size > 1,
                localNetworks = localNets,
                suggestedRanges = suggested,
                primaryLocalIp = LanUtils.getPrimaryLocalIp().orEmpty(),
                tclSelectedDeviceId = tclFirst
            )
        }
        if (tclFirst != null) loadTclKeys(tclFirst)
    }

    private fun startBackgroundLoops() {
        // Live sleep countdown + parental lock refresh every 1s
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val timers = sleepDeadlines.mapValues { ((it.value - now) / 1000L).toInt().coerceAtLeast(0) }
                    .filterValues { it > 0 }
                val lock = db.getParentalLockState()
                _uiState.update { it.copy(sleepTimersSeconds = timers, parentalLock = lock) }
            }
        }
        // Scheduler tick every 15s (exact matching date or weekly weekday+time)
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                delay(15_000L)
                runDueSchedules()
                pollActiveCastAppOnce()
                if (BuildConfig.ENABLE_DEVICE_LOCK) {
                    runCatching { com.hch.remote.lock.LockEnforcer.tick(getApplication()) }
                }
                if (db.getParentalLockState().isLockedNow) {
                    sessionManager.activeRemoteDeviceIds().forEach { devId ->
                        sessionManager.sendPowerOffIfOn(devId)
                    }
                }
            }
        }
    }

    private suspend fun runDueSchedules() {
        val cal = Calendar.getInstance()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0..Sun=6
        val nowHhMm = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val stamp = "$today $nowHhMm"
        val schedules = db.getSchedules()
        for (s in schedules) {
            val sHhMm = s.time.take(5)
            val dateMatches = if (s.date.isNotEmpty()) s.date == today else dow.toString() in s.days
            if (dateMatches && sHhMm == nowHhMm && s.lastRun != stamp) {
                db.updateScheduleResult(s.id, stamp, "⏳ Đang chạy")
                refreshSchedules()
                val steps = s.action.split("\n").filter { it.isNotBlank() }
                var err = ""
                for ((idx, step) in steps.withIndex()) {
                    if (idx > 0) delay(5000L)
                    val res = performActionInternal(step, s.targetIds)
                    err = res.firstOrNull { !it.second }?.third.orEmpty()
                    if (err.isNotEmpty()) break
                }
                val ts = SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(Date())
                val statusText = if (err.isEmpty()) "✓ Đã chạy lúc $ts" else "✗ ${err.take(80)} lúc $ts"
                db.updateScheduleResult(s.id, stamp, statusText)
                refreshSchedules()
            }
        }
    }

    private var lastResumeCheck = 0L

    /** Gọi khi mở lại app: kết nối lại những TV đang mất kết nối (trừ TV chưa ghép nối PIN). */
    fun onAppResumed() {
        val now = System.currentTimeMillis()
        if (now - lastResumeCheck < 3000L) return
        lastResumeCheck = now
        sessionManager.onAppResumed(_uiState.value.devices)
    }

    private fun connectSavedDevicesOnce() {
        val toConnect = _uiState.value.devices.filter {
            it.mode != DeviceMode.CAST && LanUtils.isPrivateIpv4(it.ip)
        }
        if (toConnect.isEmpty()) return
        val sem = Semaphore(4)
        toConnect.forEach { d ->
            viewModelScope.launch {
                sem.withPermit {
                    connectDeviceInternal(d.id, force = false, silent = true)
                }
            }
        }
    }

    fun showToast(msg: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = msg) }
        toastJob = viewModelScope.launch {
            delay(5000L)
            _uiState.update { it.copy(toastMessage = "") }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = "") }
    }

    private var statusResetJob: kotlinx.coroutines.Job? = null

    private fun setSendStatus(status: SendStatus, message: String = "", viaIr: Boolean = false) {
        _uiState.update {
            it.copy(
                sendStatus = status,
                lastStatusText = message,
                lastStatusViaIr = viaIr
            )
        }
        statusResetJob?.cancel()
        statusResetJob = viewModelScope.launch {
            delay(if (status == SendStatus.FAIL) 4200L else 2600L)
            _uiState.update {
                it.copy(sendStatus = SendStatus.IDLE, lastStatusText = "", lastStatusViaIr = false)
            }
        }
    }

    /** Thay cho toast "Đã gửi...": thành công -> đèn xanh + thanh trạng thái mảnh; lỗi -> đèn đỏ + lỗi cụ thể. */
    private fun reportResults(results: List<Triple<String, Boolean, String>>) {
        val ok = results.isNotEmpty() && results.all { it.second }
        val lang = _uiState.value.prefs.lang
        if (ok) {
            val viaIr = results.any { it.third.contains("hồng ngoại", ignoreCase = true) || it.third.contains("IR", ignoreCase = false) }
            val msg = if (viaIr) {
                Strings.t(lang, "Đã gửi qua IR", "Sent via IR")
            } else {
                Strings.t(lang, "Đã gửi lệnh", "Command sent")
            }
            setSendStatus(SendStatus.OK, message = msg, viaIr = viaIr)
        } else {
            val firstErr = results.firstOrNull { !it.second }?.third.orEmpty()
            val shortErr = firstErr.ifBlank { Strings.t(lang, "Mất kết nối LAN", "LAN disconnected") }.take(48)
            setSendStatus(SendStatus.FAIL, message = shortErr)
            showToast(results.filter { !it.second }.joinToString("\n") { "✗ ${it.first}: ${it.third}" })
        }
    }

    private fun pulseIrLed() {
        setSendStatus(SendStatus.SENDING)
        _uiState.update { it.copy(irSending = true) }
        viewModelScope.launch {
            delay(200L)
            _uiState.update { it.copy(irSending = false) }
        }
    }

    private fun checkParentalUnlocked(): Boolean {
        val lock = db.getParentalLockState()
        _uiState.update { it.copy(parentalLock = lock) }
        if (lock.isLockedNow) {
            showToast(Strings.t(_uiState.value.prefs.lang, "Đang khoá trẻ em, ngoài giờ được xem", "Parental lock active outside viewing hours"))
            return false
        }
        return true
    }

    // ---- Preferences ----
    fun updateLanguage(lang: AppLang) = updatePrefs { it.copy(lang = lang) }
    fun updateTheme(mode: ThemeMode) = updatePrefs { it.copy(themeMode = mode) }
    fun updateSkin(skin: RemoteSkin) = updatePrefs { it.copy(remoteSkin = skin) }
    fun updateLayout(layout: RemoteLayout) = updatePrefs { it.copy(remoteLayout = layout) }
    fun toggleTouchpad() {
        val next = !_uiState.value.prefs.touchpadMode
        updatePrefs { it.copy(touchpadMode = next) }
        if (next) {
            val lang = _uiState.value.prefs.lang
            val selected = _uiState.value.devices.filter { it.id in _uiState.value.prefs.selectedIds }
            val hasLgPointer = selected.any { it.mode == DeviceMode.LG }
            val msg = if (hasLgPointer) {
                Strings.t(
                    lang,
                    "Chuột LG webOS: kéo để di chuyển con trỏ TV, chạm để click.",
                    "LG webOS mouse: drag to move the TV cursor, tap to click."
                )
            } else {
                Strings.t(
                    lang,
                    "Bàn vuốt D-Pad: TV này không hỗ trợ con trỏ chuột qua mạng — vuốt để di chuyển ô chọn, chạm để OK.",
                    "D-Pad swipe mode: this TV protocol does not expose a network mouse cursor — swipe to navigate, tap for OK."
                )
            }
            showToast(msg)
        }
    }
    fun toggleRemoteOnly(enable: Boolean) { _uiState.update { it.copy(remoteOnlyMode = enable) } }
    fun setGroupMode(enable: Boolean) {
        _uiState.update { state ->
            val nextSel = if (!enable && state.prefs.selectedIds.size > 1) {
                listOf(state.prefs.selectedIds.first())
            } else state.prefs.selectedIds
            val nextPrefs = state.prefs.copy(selectedIds = nextSel)
            db.savePreferences(nextPrefs)
            state.copy(groupMode = enable, prefs = nextPrefs)
        }
    }

    private fun updatePrefs(transform: (AppPreferences) -> AppPreferences) {
        _uiState.update { state ->
            val next = transform(state.prefs)
            db.savePreferences(next)
            state.copy(prefs = next)
        }
    }

    // ---- Selection, Favorites, Groups ----
    fun selectDevice(id: Int) {
        val state = _uiState.value
        val nextIds = if (state.groupMode) {
            val cur = state.prefs.selectedIds.toMutableList()
            if (id in cur) cur.remove(id) else cur.add(id)
            cur
        } else {
            listOf(id)
        }
        updatePrefs { it.copy(selectedIds = nextIds) }
    }

    fun selectIds(ids: List<Int>, enableGroupMode: Boolean = ids.size > 1) {
        val valid = ids.filter { id -> _uiState.value.devices.any { it.id == id } }
        _uiState.update { state ->
            val nextPrefs = state.prefs.copy(selectedIds = valid)
            db.savePreferences(nextPrefs)
            state.copy(prefs = nextPrefs, groupMode = enableGroupMode)
        }
    }

    fun toggleFavoriteDevice(id: Int) {
        updatePrefs { p ->
            val set = p.favoriteIds.toMutableSet()
            if (!set.add(id)) set.remove(id)
            p.copy(favoriteIds = set.toList())
        }
    }

    fun saveGroup(name: String) {
        val ids = _uiState.value.prefs.selectedIds
        val clean = name.trim().take(60)
        if (clean.isEmpty() || ids.size < 2) {
            showToast(Strings.t(_uiState.value.prefs.lang, "Chọn ít nhất 2 thiết bị để lưu nhóm", "Select at least 2 devices"))
            return
        }
        val next = _uiState.value.groups.filter { it.name != clean } + DeviceGroup(clean, ids)
        db.saveGroups(next)
        _uiState.update { it.copy(groups = next) }
        showToast("✓ $clean")
    }

    fun deleteGroup(name: String) {
        val next = _uiState.value.groups.filter { it.name != name }
        db.saveGroups(next)
        _uiState.update { it.copy(groups = next) }
    }

    // ---- Device CRUD ----
    private fun updateDeviceInState(id: Int, transform: (TvDevice) -> TvDevice) {
        _uiState.update { state ->
            state.copy(devices = state.devices.map { if (it.id == id) transform(it) else it })
        }
    }

    private fun reloadDevicesPreservingState() {
        val live = _uiState.value.devices.associateBy { it.id }
        val fresh = db.getDevices().map { d ->
            val prev = live[d.id]
            if (!LanUtils.isPrivateIpv4(d.ip)) {
                d.copy(state = ConnectionState.ERROR, error = "IP không thuộc mạng LAN riêng. Hãy sửa IP.")
            } else if (prev != null && prev.ip == d.ip && prev.mode == d.mode && prev.port == d.port) {
                d.copy(
                    state = prev.state,
                    statusText = prev.statusText,
                    error = prev.error,
                    isOn = prev.isOn,
                    currentApp = prev.currentApp,
                    volumeLevel = prev.volumeLevel,
                    volumeMax = prev.volumeMax,
                    isMuted = prev.isMuted
                )
            } else d
        }
        val tclId = _uiState.value.tclSelectedDeviceId?.takeIf { id -> fresh.any { it.id == id && it.mode == DeviceMode.TCL } }
            ?: fresh.firstOrNull { it.mode == DeviceMode.TCL }?.id
        _uiState.update {
            val validSel = it.prefs.selectedIds.filter { id -> fresh.any { d -> d.id == id } }
            val nextPrefs = it.prefs.copy(selectedIds = validSel)
            db.savePreferences(nextPrefs)
            it.copy(devices = fresh, prefs = nextPrefs, tclSelectedDeviceId = tclId)
        }
        if (tclId != null) loadTclKeys(tclId)
    }

    fun addOrUpdateDevice(
        editId: Int?,
        name: String,
        ip: String,
        mode: DeviceMode,
        port: Int,
        autoConnectAndPair: Boolean = false
    ): Boolean {
        val cleanIp = ip.trim()
        if (!LanUtils.isPrivateIpv4(cleanIp)) {
            showToast(Strings.t(_uiState.value.prefs.lang, "Chỉ hỗ trợ IPv4 LAN riêng (10.x, 172.16-31.x, 192.168.x)", "Only private RFC1918 IPv4 allowed"))
            return false
        }
        return try {
            val saved = if (editId != null) {
                val oldIp = _uiState.value.devices.firstOrNull { it.id == editId }?.ip ?: cleanIp
                sessionManager.migrateDeviceIp(editId, oldIp, cleanIp)
                db.updateDevice(editId, name, cleanIp, mode, port)
                TvDevice(editId, name.trim().ifEmpty { "Thiết bị" }, cleanIp, mode, port)
            } else {
                db.upsertDevice(name, cleanIp, mode, port)
            }
            reloadDevicesPreservingState()
            if (autoConnectAndPair) {
                selectIds(listOf(saved.id), enableGroupMode = false)
                if (saved.mode != DeviceMode.CAST) {
                    viewModelScope.launch {
                        val ok = connectDeviceInternal(saved.id, force = true, silent = false)
                        if (!ok && saved.mode == DeviceMode.REMOTE) {
                            val err = _uiState.value.devices.firstOrNull { it.id == saved.id }?.error.orEmpty()
                            if (err.startsWith("InvalidAuth")) startPairing(saved.id)
                        }
                    }
                }
            } else {
                showToast("✓ ${saved.name}")
            }
            true
        } catch (e: Exception) {
            showToast("✗ ${e.message}")
            false
        }
    }

    fun addMultipleDiscovered(list: List<DiscoveredDevice>) {
        val addedIds = mutableListOf<Int>()
        for (d in list) {
            val mode = d.mode ?: continue
            val sugg = d.suggestion?.item
            // Chỉ dùng cổng của gợi ý khi gợi ý cùng giao thức; tránh REMOTE bị gán cổng Cast 8009.
            val port = if (sugg != null && sugg.driver == mode.id) sugg.defaultPort else mode.defaultPort
            try {
                val dev = db.upsertDevice(d.name, d.ip, mode, port)
                discoveryCache.saveFingerprintForDevice(
                    dev.id,
                    CachedDeviceFingerprint(
                        lastIp = d.ip,
                        port = port,
                        modeId = mode.id,
                        name = d.name,
                        brand = d.brand,
                        model = d.model,
                        mac = d.mac,
                        hostname = d.hostname
                    )
                )
                addedIds.add(dev.id)
            } catch (_: Exception) {}
        }
        reloadDevicesPreservingState()
        if (addedIds.isNotEmpty()) {
            selectIds(addedIds, enableGroupMode = addedIds.size > 1)
            showToast("✓ Đã thêm ${addedIds.size} thiết bị")
            addedIds.forEach { id ->
                viewModelScope.launch { connectDeviceInternal(id, force = false, silent = true, autoPair = addedIds.size == 1) }
            }
        }
    }

    fun deleteSelectedDevices(ids: List<Int>) {
        ids.forEach { id ->
            sessionManager.removeDeviceCompletely(id)
            discoveryCache.removeFingerprint(id)
            db.deleteDevice(id)
        }
        reloadDevicesPreservingState()
        showToast("✓ Đã xóa ${ids.size} thiết bị")
    }

    fun disconnectDevice(id: Int) {
        sessionManager.disconnect(id)
    }

    // ---- Connect & Pairing (delegated to TvSessionManager) ----
    fun connectDevices(ids: List<Int>, force: Boolean = true) {
        ids.forEach { id ->
            viewModelScope.launch { connectDeviceInternal(id, force = force, silent = false, autoPair = ids.size == 1) }
        }
    }

    private suspend fun connectDeviceInternal(id: Int, force: Boolean, silent: Boolean, autoPair: Boolean = false): Boolean {
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return false
        val ok = sessionManager.connect(dev, force = force, silent = silent)
        if (!ok && autoPair) maybeStartPairing(id)
        return ok
    }

    /** Android TV chưa ghép nối: mở luôn hộp nhập PIN thay vì bắt người dùng tự tìm nút PIN hay đọc lỗi SSL. */
    private suspend fun maybeStartPairing(id: Int) {
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return
        if (dev.mode != DeviceMode.REMOTE || !dev.error.startsWith("InvalidAuth")) return
        if (_uiState.value.pairingDeviceId != null) return
        showToast("TV cần ghép nối: nhập mã PIN đang hiện trên màn hình TV")
        sessionManager.startPairing(dev)
    }

    fun startPairing(deviceId: Int) {
        val dev = _uiState.value.devices.firstOrNull { it.id == deviceId } ?: return
        viewModelScope.launch { sessionManager.startPairing(dev) }
    }

    fun submitPairingPin(code: String) {
        val deviceId = _uiState.value.pairingDeviceId ?: return
        val dev = _uiState.value.devices.firstOrNull { it.id == deviceId } ?: return
        viewModelScope.launch { sessionManager.submitPairingPin(dev, code) }
    }

    fun cancelPairing(deviceId: Int? = _uiState.value.pairingDeviceId) {
        sessionManager.cancelPairing(deviceId)
    }

    // ---- Commands & Actions ----
    fun sendKey(keyName: String) {
        if (!checkParentalUnlocked()) return
        val ids = _uiState.value.prefs.selectedIds
        if (ids.isEmpty()) {
            showToast(Strings.t(_uiState.value.prefs.lang, "Chọn ít nhất một TV / Box", "Select at least one TV / Box"))
            return
        }
        if (keyName == "POWER" && ids.size > 1) {
            showToast(Strings.t(_uiState.value.prefs.lang, "Phím nguồn chỉ dùng với 1 TV. Dùng Bật/Tắt riêng cho nhóm.", "Power button is single-device only."))
            return
        }
        pulseIrLed()
        viewModelScope.launch {
            val results = ids.map { id -> sendKeyToDevice(id, keyName) }
            reportResults(results)
            refreshLogs()
        }
    }

    private suspend fun sendKeyToDevice(id: Int, keyName: String): Triple<String, Boolean, String> {
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return Triple("#$id", false, "Không tìm thấy")
        val res = sessionManager.sendKey(dev, keyName)
        db.addLog(res.first, keyName, res.third)
        return res
    }

    fun movePointer(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        if (!checkParentalUnlocked()) return
        val ids = _uiState.value.prefs.selectedIds
        val lgDevices = _uiState.value.devices.filter { it.id in ids && it.mode == DeviceMode.LG }
        if (lgDevices.isEmpty()) return
        viewModelScope.launch {
            lgDevices.forEach { dev ->
                sessionManager.movePointer(dev, dx, dy)
            }
        }
    }

    fun clickPointer() {
        if (!checkParentalUnlocked()) return
        val ids = _uiState.value.prefs.selectedIds
        val selected = _uiState.value.devices.filter { it.id in ids }
        val lgDevices = selected.filter { it.mode == DeviceMode.LG }
        if (lgDevices.isEmpty()) {
            sendKey("DPAD_CENTER")
            return
        }
        viewModelScope.launch {
            lgDevices.forEach { dev ->
                val r = sessionManager.clickPointer(dev)
                if (r is com.hch.remote.brands.BrandResult.Fail) {
                    sendKeyToDevice(dev.id, "DPAD_CENTER")
                }
            }
        }
    }

    fun performAction(action: String, overrideIds: List<Int>? = null) {
        if (!checkParentalUnlocked()) return
        val ids = overrideIds ?: _uiState.value.prefs.selectedIds
        if (ids.isEmpty()) {
            showToast(Strings.t(_uiState.value.prefs.lang, "Chọn ít nhất một TV / Box", "Select at least one TV / Box"))
            return
        }
        pulseIrLed()
        viewModelScope.launch {
            val results = performActionInternal(action, ids)
            reportResults(results)
            refreshLogs()
        }
    }

    private suspend fun performActionInternal(action: String, ids: List<Int>): List<Triple<String, Boolean, String>> {
        if (action.startsWith("key:")) {
            val key = action.removePrefix("key:")
            return ids.map { sendKeyToDevice(it, key) }
        }
        return ids.map { id ->
            val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return@map Triple("#$id", false, "Không tìm thấy")
            val res = when {
                action == "on" || action == "off" -> sessionManager.sendDiscretePower(dev, action == "on")
                action.startsWith("app:") -> sessionManager.launchApp(dev, action.removePrefix("app:"))
                else -> Triple(dev.name, false, "Lệnh không hỗ trợ")
            }
            db.addLog(res.first, action, res.third)
            res
        }
    }

    fun sendText(text: String) {
        if (!checkParentalUnlocked()) return
        val clean = text.trim()
        val ids = _uiState.value.prefs.selectedIds
        if (clean.isEmpty() || ids.isEmpty()) return
        viewModelScope.launch {
            val out = ids.map { id ->
                val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return@map "#$id: lỗi"
                sessionManager.sendText(dev, clean)
            }
            showToast(out.joinToString("\n"))
        }
    }

    /**
     * Nhận nội dung từ nút "Chia sẻ" của app khác: có link thì mở link đó trên TV,
     * chỉ có chữ thì tìm trên YouTube của TV.
     */
    fun shareToTv(text: String) {
        val url = ShareParser.extractUrl(text)
        if (url == null) {
            val q = text.trim().take(200)
            if (q.isNotEmpty()) {
                showToast("🔎 Tìm YouTube: $q")
                searchYouTube(q)
            }
            return
        }
        showToast("📺 Đang gửi lên TV: ${url.take(60)}")
        performAction("app:$url")
    }

    fun searchYouTube(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val url = "https://www.youtube.com/results?search_query=" + Uri.encode(q)
        performAction("app:$url")
    }

    fun sendUrlOrCast(url: String) {
        if (!checkParentalUnlocked()) return
        val clean = url.trim()
        if (!Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(clean)) {
            showToast("Link phải bắt đầu bằng http:// hoặc https://")
            return
        }
        val isMedia = Regex("\\.(mp4|m4v|webm|mkv|mp3|m4a|m3u8|jpe?g|png)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(clean)
        if (isMedia) {
            val mime = guessMimeFromUrl(clean)
            castDirectUrl(clean, mime)
        } else {
            performAction("app:$clean")
        }
    }

    /**
     * Giọng nói: điện thoại nhận diện thành chữ rồi gửi sang TV.
     *  - "tìm / search ..." -> tìm trên YouTube của TV
     *  - "gõ / nhập / type ..." -> gõ chữ vào ô đang chọn trên TV
     *  - lệnh quen thuộc (tăng tiếng, về trang chủ, mở YouTube...) -> phím / app tương ứng
     *  - câu khác -> tìm trên YouTube
     */
    fun handleVoiceTranscript(transcript: String) {
        val text = transcript.trim()
        if (text.isEmpty()) return
        Regex("^(gõ|nhập|type)\\s+(.+)", RegexOption.IGNORE_CASE).find(text)?.let {
            showToast("🎤 Gõ: ${it.groupValues[2]}")
            sendText(it.groupValues[2])
            return
        }
        Regex("^(tìm kiếm|tìm|search|find)\\s+(.+)", RegexOption.IGNORE_CASE).find(text)?.let {
            showToast("🎤 Tìm YouTube: ${it.groupValues[2]}")
            searchYouTube(it.groupValues[2])
            return
        }
        val action = Strings.parseVoiceCommand(text, _uiState.value.shortcuts)
        if (action != null) {
            showToast("🎤 \"$text\" → $action")
            performAction(action)
        } else {
            showToast("🎤 Tìm YouTube: $text")
            searchYouTube(text)
        }
    }

    // ---- Sleep Timer ----
    fun setSleepTimer(minutes: Int) {
        if (!checkParentalUnlocked()) return
        val ids = _uiState.value.prefs.selectedIds.filter { id ->
            _uiState.value.devices.any { it.id == id && it.mode == DeviceMode.REMOTE }
        }
        if (ids.isEmpty()) {
            showToast("Chọn Android TV / Box để hẹn giờ tắt")
            return
        }
        ids.forEach { id ->
            sleepJobs.remove(id)?.cancel()
            sleepDeadlines.remove(id)
            if (minutes > 0) {
                sleepDeadlines[id] = System.currentTimeMillis() + minutes * 60_000L
                sleepJobs[id] = viewModelScope.launch {
                    delay(minutes * 60_000L)
                    performActionInternal("off", listOf(id))
                    sleepDeadlines.remove(id)
                }
            }
        }
        showToast(if (minutes > 0) "😴 Hẹn tắt sau ${minutes}′" else "✓ Đã hủy hẹn tắt")
    }

    // ---- Discovery (progressive + cancellable) ----
    fun scanNetwork(includeExtra: Boolean, rawRangesText: String? = null) {
        if (_uiState.value.isScanning) return
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    scanPartialDevices = emptyList(),
                    scanStatus = if (includeExtra) "Đang quét LAN + dải bổ sung…" else "Đang quét mạng LAN…"
                )
            }
            try {
                val extraRanges = if (rawRangesText != null) {
                    val parsedList = rawRangesText.split(Regex("[,;\\s]+")).filter { it.isNotBlank() }
                    saveExtraRanges(parsedList)
                    parsedList
                } else if (includeExtra) _uiState.value.prefs.extraScanRanges else emptyList()

                if (includeExtra && extraRanges.isEmpty()) {
                    throw IllegalArgumentException("Chọn hoặc nhập ít nhất một dải IP bổ sung")
                }

                val existingMap = _uiState.value.devices.associate { it.ip to it.mode }
                val report = discovery.discover(
                    extraRangesRaw = if (includeExtra) extraRanges else emptyList(),
                    existingDeviceIps = existingMap
                ) { scanned, total, partial ->
                    _uiState.update {
                        it.copy(
                            scanPartialDevices = partial,
                            scanStatus = "Đang quét $scanned/$total IP • tạm tìm thấy ${partial.size} thiết bị…"
                        )
                    }
                }
                reconcileDhcpIpChanges(report.devices)
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanPartialDevices = emptyList(),
                        lastScanReport = report,
                        scanStatus = "Đã quét ${report.scannedCount} IP trong ${report.networks.joinToString(", ")} • ${report.durationSeconds}s • ${report.aliveCount} hoạt động • ${report.devices.size} nhận dạng"
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanStatus = Strings.t(it.prefs.lang, "Đã dừng quét mạng LAN.", "LAN scan stopped.")
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanPartialDevices = emptyList(),
                        scanStatus = "⚠ ${e.message}"
                    )
                }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _uiState.update {
            it.copy(
                isScanning = false,
                scanStatus = Strings.t(it.prefs.lang, "Đã dừng quét mạng LAN.", "LAN scan stopped.")
            )
        }
    }

    fun saveExtraRanges(ranges: List<String>) {
        val (valid, errors) = LanUtils.parseExtraRanges(ranges)
        if (errors.isNotEmpty()) {
            showToast("⚠ ${errors.joinToString("; ")}")
            return
        }
        updatePrefs { it.copy(extraScanRanges = valid.map { r -> r.cidrString }) }
    }

    suspend fun identifyIp(ip: String): DiscoveredDevice? {
        return try {
            discovery.identifySingleIp(ip)
        } catch (e: Exception) {
            showToast("⚠ ${e.message}")
            null
        }
    }

    suspend fun testTcpPort(ip: String, port: Int): Pair<String, Int?> {
        if (!LanUtils.isPrivateIpv4(ip)) return "IP ngoài mạng LAN riêng" to null
        return TclLegacyDriver.probePort(ip, port, 2500)
    }

    suspend fun sendTclTestVolumeDown(ip: String, port: Int): Result<String> {
        return try {
            TclLegacyDriver.sendRawKey(ip, port, "VOL_DOWN", retryOnConnectError = true)
            Result.success("Đã gửi lệnh giảm âm lượng (TV không báo xác nhận)")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- Shortcuts ----
    fun addShortcut(name: String, appUrl: String) {
        if (name.isBlank() || appUrl.isBlank()) return
        db.addShortcut(name, appUrl)
        _uiState.update { it.copy(shortcuts = db.getShortcuts()) }
        showToast("✓ $name")
    }

    fun deleteShortcut(id: Int) {
        db.deleteShortcut(id)
        _uiState.update { it.copy(shortcuts = db.getShortcuts()) }
    }

    // ---- Schedules ----
    fun addSchedule(time: String, days: String, date: String, actions: List<String>) {
        val ids = _uiState.value.prefs.selectedIds
        if (ids.isEmpty()) {
            showToast("Hãy chọn thiết bị nhận lịch")
            return
        }
        if (actions.isEmpty() || (days.isEmpty() && date.isEmpty())) {
            showToast("Chọn ngày/thứ và ít nhất một thao tác")
            return
        }
        db.addSchedule(time, days, date, actions.joinToString("\n"), ids)
        refreshSchedules()
        showToast("✓ Đã lưu lịch")
    }

    fun deleteSchedule(id: Int) {
        db.deleteSchedule(id)
        refreshSchedules()
    }

    private fun refreshSchedules() {
        _uiState.update { it.copy(schedules = db.getSchedules()) }
        ScheduleAlarmHelper.scheduleNextAlarm(getApplication())
    }

    // ---- Backup & Restore (excludes Keystore keys & PIN hash) ----
    fun exportBackupJson(): String = db.exportBackupJson()

    fun importBackupJson(raw: String) {
        db.importBackupJson(raw).fold(
            onSuccess = { msg ->
                loadInitialData()
                ScheduleAlarmHelper.scheduleNextAlarm(getApplication())
                showToast("✓ $msg")
            },
            onFailure = { e ->
                showToast("✗ ${e.message}")
            }
        )
    }

    // ---- Channels, Scenes, Parental Lock ----
    fun addChannel(name: String, number: String) {
        val num = number.filter { it.isDigit() }.take(4)
        if (name.isBlank() || num.isEmpty()) return
        val next = _uiState.value.channels + FavoriteChannel(UUID.randomUUID().toString(), name.trim().take(30), num)
        db.saveChannels(next)
        _uiState.update { it.copy(channels = next) }
    }

    fun deleteChannel(id: String) {
        val next = _uiState.value.channels.filter { it.id != id }
        db.saveChannels(next)
        _uiState.update { it.copy(channels = next) }
    }

    fun tuneChannel(channel: FavoriteChannel) {
        if (!checkParentalUnlocked()) return
        viewModelScope.launch {
            showToast("📺 ${channel.name} (${channel.number})")
            for (ch in channel.number) {
                performActionInternal("key:KEYCODE_$ch", _uiState.value.prefs.selectedIds)
                delay(300L)
            }
        }
    }

    fun addScene(name: String, appUrl: String, volumeDelta: Int, sleepMinutes: Int) {
        if (name.isBlank()) return
        val next = _uiState.value.scenes + SceneAction(
            id = UUID.randomUUID().toString(),
            name = name.trim().take(30),
            appUrl = appUrl.trim().take(280),
            volumeDelta = volumeDelta.coerceIn(-20, 20),
            sleepMinutes = sleepMinutes.coerceIn(0, 600)
        )
        db.saveScenes(next)
        _uiState.update { it.copy(scenes = next) }
    }

    fun deleteScene(id: String) {
        val next = _uiState.value.scenes.filter { it.id != id }
        db.saveScenes(next)
        _uiState.update { it.copy(scenes = next) }
    }

    fun runScene(scene: SceneAction) {
        if (!checkParentalUnlocked()) return
        val ids = _uiState.value.prefs.selectedIds
        if (ids.isEmpty()) { showToast("Chọn thiết bị trước"); return }
        viewModelScope.launch {
            showToast("🎬 ${scene.name}…")
            performActionInternal("on", ids)
            delay(3500L)
            if (scene.appUrl.isNotBlank()) {
                performActionInternal("app:${scene.appUrl}", ids)
                delay(1500L)
            }
            if (scene.volumeDelta != 0) {
                val key = if (scene.volumeDelta > 0) "key:VOLUME_UP" else "key:VOLUME_DOWN"
                repeat(kotlin.math.abs(scene.volumeDelta)) {
                    performActionInternal(key, ids)
                    delay(200L)
                }
            }
            if (scene.sleepMinutes > 0) setSleepTimer(scene.sleepMinutes)
            showToast("✓ ${scene.name}")
        }
    }

    fun saveParentalLock(pin: String, enabled: Boolean, start: String, end: String, extraMinutes: Int = 0): Boolean {
        val res = db.updateParentalLock(pin, enabled, start, end, extraMinutes)
        return res.fold(
            onSuccess = { st ->
                _uiState.update { it.copy(parentalLock = st) }
                showToast("✓ Đã cập nhật khóa trẻ em")
                true
            },
            onFailure = { e ->
                showToast("✗ ${e.message}")
                false
            }
        )
    }

    // ---- Logs ----
    fun refreshLogs() {
        _uiState.update { it.copy(logs = db.getLogs(100)) }
    }

    // ---- Cast Media Queue ----
    fun addMediaUris(uris: List<Uri>) {
        val context: Context = getApplication()
        val resolver = context.contentResolver
        val items = mutableListOf<CastQueueItem>()
        for (uri in uris) {
            var displayName = "media_${System.currentTimeMillis()}"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) displayName = c.getString(0) ?: displayName
            }
            val mime = resolver.getType(uri) ?: guessMimeFromUrl(displayName)
            val isImage = mime.startsWith("image/")
            items.add(
                CastQueueItem(
                    id = UUID.randomUUID().toString(),
                    name = displayName.take(120),
                    uriString = uri.toString(),
                    mimeType = mime,
                    isImage = isImage
                )
            )
        }
        _uiState.update { it.copy(castQueue = (it.castQueue + items).take(50)) }
        showToast("✓ Đã thêm ${items.size} file vào hàng đợi")
    }

    fun moveCastItem(id: String, up: Boolean) {
        val list = _uiState.value.castQueue.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val target = if (up) idx - 1 else idx + 1
        if (target !in list.indices) return
        val tmp = list[idx]
        list[idx] = list[target]
        list[target] = tmp
        _uiState.update { it.copy(castQueue = list) }
    }

    fun removeCastItem(id: String) {
        _uiState.update { it.copy(castQueue = it.castQueue.filter { q -> q.id != id }) }
    }

    fun clearCastQueue() {
        stopCast()
        mediaServer.clear()
        _uiState.update { it.copy(castQueue = emptyList(), currentCastItemId = null) }
    }

    fun updateSlideSeconds(sec: Int) = updatePrefs { it.copy(imageSlideSeconds = sec.coerceIn(3, 600)) }
    fun toggleRepeatQueue() = updatePrefs { it.copy(repeatQueue = !it.repeatQueue) }

    fun playCastQueue(startId: String? = null) {
        if (!checkParentalUnlocked()) return
        val queue = _uiState.value.castQueue
        if (queue.isEmpty()) { showToast("Danh sách đang trống"); return }
        val ids = _uiState.value.prefs.selectedIds
        if (ids.isEmpty()) { showToast("Chọn ít nhất một thiết bị"); return }
        val startIndex = if (startId != null) queue.indexOfFirst { it.id == startId }.coerceAtLeast(0) else 0
        castQueueJob?.cancel()
        castQueueJob = viewModelScope.launch {
            val port = mediaServer.ensureStarted()
            val phoneIp = LanUtils.getPrimaryLocalIp()
            if (phoneIp == null) {
                _uiState.update { it.copy(castMessage = "⚠ Không tìm thấy IP Wi-Fi/LAN") }
                return@launch
            }
            var idx = startIndex
            var consecutiveErrors = 0
            while (idx in _uiState.value.castQueue.indices) {
                val queueNow = _uiState.value.castQueue
                val item = queueNow[idx]
                CastForegroundService.start(getApplication(), item.name)
                _uiState.update {
                    it.copy(
                        currentCastItemId = item.id,
                        castMessage = "Đang gửi (${idx + 1}/${queueNow.size}): ${item.name}"
                    )
                }
                val token = mediaServer.registerUri(Uri.parse(item.uriString), item.mimeType)
                val url = "http://$phoneIp:$port/media/$token"
                var primarySuccessIp: String? = null
                val results = ids.map { id ->
                    val d = _uiState.value.devices.firstOrNull { it.id == id } ?: return@map "#$id: lỗi"
                    try {
                        val res = CastMediaClient.castMedia(d.ip, 8009, url, item.mimeType, item.name)
                        if (primarySuccessIp == null) primarySuccessIp = d.ip
                        "✓ ${d.name}: $res"
                    } catch (e: Exception) {
                        "✗ ${d.name}: ${e.message}"
                    }
                }
                _uiState.update {
                    it.copy(castMessage = "(${idx + 1}/${queueNow.size}) ${results.joinToString(" | ")}")
                }

                if (primarySuccessIp == null) {
                    consecutiveErrors++
                    if (consecutiveErrors >= _uiState.value.castQueue.size) {
                        _uiState.update {
                            it.copy(
                                currentCastItemId = null,
                                castMessage = "✗ Không phát được mục nào trong danh sách"
                            )
                        }
                        CastForegroundService.stop(getApplication())
                        break
                    }
                    delay(1_200L)
                } else {
                    consecutiveErrors = 0
                    if (item.isImage) {
                        delay(_uiState.value.prefs.imageSlideSeconds * 1000L)
                    } else {
                        // Chờ video/nhạc phát xong trên TV rồi mới tự chuyển sang mục tiếp theo
                        delay(2_000L)
                        var seenActive = false
                        var idleTicksBeforeStart = 0
                        var missingTicks = 0
                        var stoppedByUser = false
                        val pollIp = primarySuccessIp!!
                        while (true) {
                            val st = CastMediaClient.getMediaStatus(pollIp, 8009)
                            if (st == null) {
                                missingTicks++
                                if ((seenActive && missingTicks >= 3) || (!seenActive && missingTicks >= 5)) {
                                    stoppedByUser = seenActive
                                    break
                                }
                            } else {
                                missingTicks = 0
                                when (st.playerState) {
                                    "PLAYING", "BUFFERING", "PAUSED" -> {
                                        seenActive = true
                                        idleTicksBeforeStart = 0
                                    }
                                    "IDLE" -> {
                                        if (st.idleReason == "CANCELLED") {
                                            stoppedByUser = true
                                            break
                                        }
                                        if (st.idleReason == "FINISHED" || st.idleReason == "ERROR") {
                                            break
                                        }
                                        if (seenActive) {
                                            break
                                        }
                                        idleTicksBeforeStart++
                                        if (idleTicksBeforeStart >= 6) {
                                            break
                                        }
                                    }
                                }
                            }
                            delay(2_000L)
                        }
                        if (stoppedByUser) {
                            _uiState.update {
                                it.copy(
                                    currentCastItemId = null,
                                    castMessage = "Đã dừng danh sách phát."
                                )
                            }
                            CastForegroundService.stop(getApplication())
                            break
                        }
                    }
                }

                val updatedQueue = _uiState.value.castQueue
                if (updatedQueue.isEmpty()) {
                    _uiState.update { it.copy(currentCastItemId = null) }
                    CastForegroundService.stop(getApplication())
                    break
                }
                val currentPos = updatedQueue.indexOfFirst { it.id == item.id }
                idx = if (currentPos >= 0) currentPos + 1 else idx + 1
                if (idx >= updatedQueue.size) {
                    if (_uiState.value.prefs.repeatQueue) {
                        idx = 0
                    } else {
                        _uiState.update {
                            it.copy(
                                currentCastItemId = null,
                                castMessage = "✓ Đã phát hết danh sách (${updatedQueue.size} mục)"
                            )
                        }
                        CastForegroundService.stop(getApplication())
                        break
                    }
                }
            }
        }
    }

    fun castDirectUrl(url: String, mime: String) {
        if (!checkParentalUnlocked()) return
        val ids = _uiState.value.prefs.selectedIds
        if (ids.isEmpty()) { showToast("Chọn thiết bị trước"); return }
        viewModelScope.launch {
            val results = ids.map { id ->
                val d = _uiState.value.devices.firstOrNull { it.id == id } ?: return@map "#$id: lỗi"
                try {
                    val res = CastMediaClient.castMedia(d.ip, 8009, url, mime)
                    "✓ ${d.name}: $res"
                } catch (e: Exception) {
                    "✗ ${d.name}: ${e.message}"
                }
            }
            val msg = results.joinToString(" | ")
            _uiState.update { it.copy(castMessage = msg) }
            showToast(msg)
        }
    }

    fun controlCast(action: String) {
        val ids = _uiState.value.prefs.selectedIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val results = ids.map { id ->
                val d = _uiState.value.devices.firstOrNull { it.id == id } ?: return@map "#$id: lỗi"
                try {
                    val res = CastMediaClient.control(d.ip, 8009, action)
                    "✓ ${d.name}: $res"
                } catch (e: Exception) {
                    "✗ ${d.name}: ${e.message}"
                }
            }
            _uiState.update { it.copy(castMessage = results.joinToString(" | ")) }
        }
    }

    fun stopCast() {
        castQueueJob?.cancel()
        CastForegroundService.stop(getApplication())
        _uiState.update { it.copy(currentCastItemId = null, castAppName = "") }
        controlCast("stop")
    }

    /** Dừng cả Cast media lẫn phiên trình chiếu Google Cast đang chạy trên TV. */
    fun stopAllCasting(onComplete: ((stillMirroring: Boolean) -> Unit)? = null) {
        val app = getApplication<Application>()
        val lang = _uiState.value.prefs.lang
        castQueueJob?.cancel()
        CastForegroundService.stop(app)
        val targets = _uiState.value.devices.filter { dev ->
            LanUtils.isPrivateIpv4(dev.ip) &&
                (dev.id in _uiState.value.prefs.selectedIds || dev.mode == DeviceMode.CAST || dev.mode == DeviceMode.REMOTE)
        }
        _uiState.update { it.copy(currentCastItemId = null, castAppName = "") }
        viewModelScope.launch {
            var stoppedAny = false
            targets.forEach { dev ->
                val ok = runCatching {
                    CastMediaClient.control(dev.ip, 8009, "stop")
                    true
                }.getOrDefault(false)
                if (ok) stoppedAny = true
            }
            val status = com.hch.remote.mirror.ScreenMirror.detectMirrorDisplay(app)
            _uiState.update {
                it.copy(
                    isScreenMirroring = status.isMirroring,
                    mirrorDisplayName = status.displayName,
                    castMessage = if (status.isMirroring) {
                        Strings.t(lang, "Đã gửi lệnh dừng Cast. Vẫn phát hiện màn hình không dây.", "Sent Cast stop command. Wireless display is still active.")
                    } else {
                        Strings.t(lang, "Đã ngưng trình chiếu.", "Casting stopped.")
                    }
                )
            }
            if (status.isMirroring) {
                showToast(
                    Strings.t(
                        lang,
                        "Đã gửi lệnh dừng Cast. Nếu TV vẫn chiếu (Smart View / Miracast), hãy ngắt kết nối trong cài đặt Cast.",
                        "Cast stop sent. If still mirroring (Smart View / Miracast), disconnect in Cast settings."
                    )
                )
            } else if (stoppedAny || targets.isEmpty()) {
                showToast(Strings.t(lang, "✓ Đã ngưng trình chiếu trên TV", "✓ Stopped casting on TV"))
            }
            onComplete?.invoke(status.isMirroring)
        }
    }

    private fun guessMimeFromUrl(nameOrUrl: String): String {
        val clean = nameOrUrl.substringBefore('?').lowercase(Locale.ROOT)
        return when {
            clean.endsWith(".mp4") || clean.endsWith(".m4v") -> "video/mp4"
            clean.endsWith(".webm") -> "video/webm"
            clean.endsWith(".mkv") -> "video/x-matroska"
            clean.endsWith(".m3u8") -> "application/x-mpegurl"
            clean.endsWith(".mp3") -> "audio/mpeg"
            clean.endsWith(".m4a") -> "audio/mp4"
            clean.endsWith(".aac") -> "audio/aac"
            clean.endsWith(".wav") -> "audio/wav"
            clean.endsWith(".flac") -> "audio/flac"
            clean.endsWith(".png") -> "image/png"
            clean.endsWith(".gif") -> "image/gif"
            clean.endsWith(".webp") -> "image/webp"
            else -> "image/jpeg"
        }
    }

    // ---- TCL Diagnostic Lab ----
    fun selectTclLabDevice(id: Int) {
        _uiState.update { it.copy(tclSelectedDeviceId = id) }
        loadTclKeys(id)
    }

    private fun loadTclKeys(deviceId: Int) {
        val results = db.getTclKeyResults(deviceId)
        val rows = DeviceCatalog.TCL_ALL_KEYS.map { key ->
            val mapped = DeviceCatalog.TCL_KEYMAP.entries.filter { it.value == key }.map { it.key }
            val r = results[key]
            TclKeyStatus(key, mapped, r?.first.orEmpty(), r?.second.orEmpty())
        }
        _uiState.update { it.copy(tclKeyStatuses = rows) }
    }

    fun sendTclLabKey(key: String) {
        val id = _uiState.value.tclSelectedDeviceId ?: return
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            try {
                TclLegacyDriver.sendRawKey(dev.ip, dev.port, key, retryOnConnectError = key != "POWER")
                val msg = "COMMAND_UNCONFIRMED: đã gửi TR_KEY_$key"
                db.addLog(dev.name, "TEST TR_KEY_$key", msg)
                _uiState.update { it.copy(tclLabOutput = msg) }
                refreshLogs()
            } catch (e: Exception) {
                val msg = "LỖI: ${e.message}"
                db.addLog(dev.name, "TEST TR_KEY_$key", msg)
                _uiState.update { it.copy(tclLabOutput = msg) }
            }
        }
    }

    fun markTclLabKey(key: String, result: String) {
        val id = _uiState.value.tclSelectedDeviceId ?: return
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return
        db.markTclKey(id, key, result)
        db.addLog(dev.name, "ĐÁNH DẤU TR_KEY_$key", result)
        loadTclKeys(id)
    }

    fun runTclDiagnostics() {
        val id = _uiState.value.tclSelectedDeviceId ?: return
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(tclDiagBusy = true, tclLabOutput = "Đang chẩn đoán 22 cổng + UPnP + DIAL…") }
            val report = TclLegacyDriver.runDiagnostics(dev.ip)
            val openPorts = report.ports.filterValues { it.first == "MỞ" }.keys.toList()
            val summary = buildString {
                appendLine("IP: ${report.ip} (${report.timestamp})")
                appendLine("Cổng mở: ${openPorts.joinToString(", ").ifEmpty { "Không có" }}")
                appendLine("Cast 8009: ${report.castState}")
                if (report.upnp.isNotEmpty()) appendLine("UPnP: ${report.upnp}")
                appendLine("DIAL: ${report.dialUrl.ifEmpty { "không" }}")
                appendLine("YouTube DIAL: ${report.dialYoutubeStatus}")
            }
            val json = JSONObject().apply {
                put("ip", report.ip)
                put("timestamp", report.timestamp)
                put("open_ports", JSONArray(openPorts))
                put("upnp", JSONObject(report.upnp))
                put("dial_url", report.dialUrl)
                put("dial_youtube", report.dialYoutubeStatus)
            }.toString(2)
            db.saveTclDiagnosticJson(id, json)
            db.addLog(dev.name, "CHẨN ĐOÁN", "cổng mở: $openPorts")
            _uiState.update { it.copy(tclDiagBusy = false, tclDiagReport = report, tclLabOutput = summary) }
            refreshLogs()
        }
    }

    fun runTclDial(launch: Boolean) {
        val id = _uiState.value.tclSelectedDeviceId ?: return
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            try {
                val res = TclLegacyDriver.dialAction(dev.ip, launch)
                db.addLog(dev.name, if (launch) "DIAL launch" else "DIAL status", res)
                _uiState.update { it.copy(tclLabOutput = res) }
            } catch (e: Exception) {
                _uiState.update { it.copy(tclLabOutput = "LỖI: ${e.message}") }
            }
        }
    }

    fun buildTclReportText(asJson: Boolean): String {
        val id = _uiState.value.tclSelectedDeviceId ?: return ""
        val dev = _uiState.value.devices.firstOrNull { it.id == id } ?: return ""
        val keys = db.getTclKeyResults(id)
        val diag = db.getLatestTclDiagnosticJson(id)
        val logs = db.getLogs(100).filter { it.device == dev.name }
        if (asJson) {
            return JSONObject().apply {
                put("app", "v${BuildConfig.VERSION_NAME}")
                put("device", JSONObject().apply {
                    put("name", dev.name); put("ip", dev.ip); put("port", dev.port); put("mode", dev.mode.id)
                })
                put("diagnose", diag?.second?.let { JSONObject(it) } ?: JSONObject.NULL)
                put("keys", JSONArray().apply {
                    keys.toSortedMap().forEach { (k, v) ->
                        put(JSONObject().apply { put("key", k); put("result", v.first); put("ts", v.second) })
                    }
                })
            }.toString(2)
        }
        return buildString {
            appendLine("BÁO CÁO KIỂM THỬ TV TCL - HCH Remote v${BuildConfig.VERSION_NAME}")
            appendLine("Thiết bị: ${dev.name} ${dev.ip}:${dev.port}")
            appendLine("\n== KẾT QUẢ TỪNG PHÍM ==")
            keys.toSortedMap().forEach { (k, v) ->
                appendLine("TR_KEY_$k: ${v.first.uppercase()} (${v.second})")
            }
            appendLine("\n== CHẨN ĐOÁN ==")
            appendLine(diag?.second ?: "(chưa chạy)")
            appendLine("\n== NHẬT KÝ ==")
            logs.forEach { appendLine("${it.timeUtc} | ${it.action} | ${it.result}") }
        }
    }

    /**
     * Automatically updates saved TV IP addresses if DHCP assigned a new lease,
     * preserving pairing certificates via TvSessionManager.migrateDeviceIp().
     */
    private fun reconcileDhcpIpChanges(discovered: List<DiscoveredDevice>) {
        if (discovered.isEmpty()) return
        val savedList = _uiState.value.devices
        val discoveredIps = discovered.map { it.ip }.toSet()
        var migrated = 0
        for (saved in savedList) {
            if (saved.ip in discoveredIps) {
                discovered.firstOrNull { it.ip == saved.ip }?.let { d ->
                    discoveryCache.saveFingerprintForDevice(
                        saved.id,
                        CachedDeviceFingerprint(
                            lastIp = d.ip,
                            port = saved.port,
                            modeId = saved.mode.id,
                            name = d.name.ifBlank { saved.name },
                            brand = d.brand,
                            model = d.model,
                            mac = d.mac,
                            hostname = d.hostname
                        )
                    )
                }
                continue
            }
            val match = discoveryCache.findByDevice(saved, discovered) ?: continue
            if (!LanUtils.isPrivateIpv4(match.ip) || match.ip == saved.ip) continue
            sessionManager.migrateDeviceIp(saved.id, saved.ip, match.ip)
            runCatching { db.updateDevice(saved.id, saved.name, match.ip, saved.mode, saved.port) }
            discoveryCache.saveFingerprintForDevice(
                saved.id,
                CachedDeviceFingerprint(
                    lastIp = match.ip,
                    port = saved.port,
                    modeId = saved.mode.id,
                    name = match.name.ifBlank { saved.name },
                    brand = match.brand,
                    model = match.model,
                    mac = match.mac,
                    hostname = match.hostname
                )
            )
            migrated++
        }
        if (migrated > 0) {
            reloadDevicesPreservingState()
            showToast("↻ Đã tự cập nhật IP mới (DHCP) cho $migrated TV")
        }
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
        com.hch.remote.mirror.ScreenMirror.unregisterListener(getApplication(), mirrorDisplayListener)
        mirrorDisplayListener = null
        CastForegroundService.stop(getApplication())
        sessionManager.closeAll()
        mediaServer.stop()
    }
}
