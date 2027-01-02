package com.hch.remote.network

import android.content.Context
import com.hch.remote.data.DeviceMode
import com.hch.remote.data.DiscoveredDevice
import com.hch.remote.data.LanUtils
import com.hch.remote.data.TvDevice
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class CachedDeviceFingerprint(
    val lastIp: String,
    val port: Int,
    val modeId: String,
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val mac: String = "",
    val hostname: String = "",
    val lastSeenMs: Long = System.currentTimeMillis()
)

/**
 * Pure matching logic for detecting when a saved TV received a new IP from DHCP.
 * Priority: exact normalized MAC -> unique hostname -> unique (mode + normalized name + model).
 */
object DiscoveryMatcher {
    fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()

    fun findDhcpReplacement(
        saved: TvDevice,
        savedFingerprint: CachedDeviceFingerprint?,
        candidates: List<DiscoveredDevice>
    ): DiscoveredDevice? {
        if (candidates.isEmpty()) return null
        val compatible = candidates.filter { c ->
            c.deviceKind != "non_tv" && (c.mode == null || c.mode == saved.mode ||
                (saved.mode == DeviceMode.REMOTE && 6466 in c.ports))
        }
        if (compatible.isEmpty()) return null

        // 1) Exact normalized MAC match (strongest signal across DHCP leases)
        val savedMac = LanUtils.normalizeMac(savedFingerprint?.mac)
        if (savedMac.isNotEmpty()) {
            val macMatches = compatible.filter {
                LanUtils.normalizeMac(it.mac) == savedMac ||
                    it.reportedMacs.any { rm -> LanUtils.normalizeMac(rm) == savedMac }
            }
            if (macMatches.size == 1) return macMatches.first()
        }

        // 2) Exact hostname match (when non-empty and unique)
        val savedHost = savedFingerprint?.hostname?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (savedHost.isNotEmpty()) {
            val hostMatches = compatible.filter { it.hostname.trim().lowercase(Locale.ROOT) == savedHost }
            if (hostMatches.size == 1) return hostMatches.first()
        }

        // 3) Unique friendly name + model (or exact saved name + mode)
        val targetName = normalize(savedFingerprint?.name?.ifBlank { saved.name } ?: saved.name)
        val targetModel = normalize(savedFingerprint?.model.orEmpty())
        if (targetName.isNotEmpty()) {
            val nameModelMatches = compatible.filter { c ->
                val cName = normalize(c.name)
                val cModel = normalize(c.model)
                val nameHit = cName == targetName || (cName.isNotEmpty() && cName == normalize(saved.name))
                val modelHit = targetModel.isEmpty() || cModel.isEmpty() || cModel == targetModel
                nameHit && modelHit
            }
            if (nameModelMatches.size == 1) return nameModelMatches.first()
        }

        return null
    }
}

/**
 * Lightweight persistent cache of discovered TV fingerprints and recent IP addresses.
 * Enables fast Tier-1 probing and seamless DHCP IP-change re-identification without modifying SQLite schema.
 */
class DiscoveryCache(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "discovery_cache"
        private const val KEY_DEVICE_FPS = "saved_device_fingerprints"
        private const val KEY_LAST_IPS = "recent_lan_ips"
        private const val MAX_RECENT_IPS = 32
    }

    fun getRecentIps(): List<String> {
        val raw = prefs.getString(KEY_LAST_IPS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.filter { LanUtils.isPrivateIpv4(it) }
        }.getOrDefault(emptyList())
    }

    fun recordDiscovered(devices: List<DiscoveredDevice>) {
        if (devices.isEmpty()) return
        val recent = LinkedHashSet<String>()
        devices.filter { it.deviceKind != "non_tv" && LanUtils.isPrivateIpv4(it.ip) }
            .forEach { recent.add(it.ip) }
        getRecentIps().forEach { if (recent.size < MAX_RECENT_IPS) recent.add(it) }
        prefs.edit().putString(KEY_LAST_IPS, JSONArray(recent.take(MAX_RECENT_IPS)).toString()).apply()
    }

    fun saveFingerprintForDevice(deviceId: Int, fp: CachedDeviceFingerprint) {
        val root = readFingerprintsJson()
        root.put(
            deviceId.toString(),
            JSONObject().apply {
                put("ip", fp.lastIp)
                put("port", fp.port)
                put("mode", fp.modeId)
                put("name", fp.name)
                put("brand", fp.brand)
                put("model", fp.model)
                put("mac", LanUtils.normalizeMac(fp.mac))
                put("hostname", fp.hostname)
                put("seen", fp.lastSeenMs)
            }
        )
        prefs.edit().putString(KEY_DEVICE_FPS, root.toString()).apply()
    }

    fun getFingerprintForDevice(deviceId: Int): CachedDeviceFingerprint? {
        val o = readFingerprintsJson().optJSONObject(deviceId.toString()) ?: return null
        return CachedDeviceFingerprint(
            lastIp = o.optString("ip"),
            port = o.optInt("port", 6466),
            modeId = o.optString("mode", "remote"),
            name = o.optString("name"),
            brand = o.optString("brand"),
            model = o.optString("model"),
            mac = o.optString("mac"),
            hostname = o.optString("hostname"),
            lastSeenMs = o.optLong("seen", 0L)
        )
    }

    fun removeFingerprint(deviceId: Int) {
        val root = readFingerprintsJson()
        root.remove(deviceId.toString())
        prefs.edit().putString(KEY_DEVICE_FPS, root.toString()).apply()
    }

    fun findByDevice(saved: TvDevice, candidates: List<DiscoveredDevice>): DiscoveredDevice? =
        DiscoveryMatcher.findDhcpReplacement(saved, getFingerprintForDevice(saved.id), candidates)

    private fun readFingerprintsJson(): JSONObject {
        val raw = prefs.getString(KEY_DEVICE_FPS, "{}") ?: "{}"
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }
}
