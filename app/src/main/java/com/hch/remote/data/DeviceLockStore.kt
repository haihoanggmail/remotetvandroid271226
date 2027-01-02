package com.hch.remote.data

import android.content.Context

/** Lưu quy tắc khóa theo từng TV và trạng thái đang khóa (để biết khi nào cần gỡ thông báo). */
class DeviceLockStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("device_locks", Context.MODE_PRIVATE)

    fun all(): List<DeviceLockRule> = DeviceLockLogic.decode(prefs.getString("rules", "") ?: "")

    fun get(deviceId: Int): DeviceLockRule = all().firstOrNull { it.deviceId == deviceId } ?: DeviceLockRule(deviceId)

    fun save(rule: DeviceLockRule) {
        val list = all().filter { it.deviceId != rule.deviceId } + rule
        prefs.edit().putString("rules", DeviceLockLogic.encode(list)).apply()
    }

    fun lockActive(deviceId: Int): Boolean = prefs.getBoolean("active_$deviceId", false)
    fun setLockActive(deviceId: Int, v: Boolean) = prefs.edit().putBoolean("active_$deviceId", v).apply()

    fun lastShownAt(deviceId: Int): Long = prefs.getLong("shown_$deviceId", 0L)
    fun setLastShownAt(deviceId: Int, t: Long) = prefs.edit().putLong("shown_$deviceId", t).apply()

    /** Còn việc cần báo thức nền mỗi phút không (có quy tắc bật, hoặc còn thông báo cần gỡ). */
    fun needsTick(): Boolean {
        val rules = all()
        return rules.any { it.enabled } || rules.any { lockActive(it.deviceId) }
    }
}
