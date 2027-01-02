package com.hch.remote.data

import android.content.Context

/** Vài tùy chọn nhỏ lưu riêng (không đụng tới cơ sở dữ liệu chính). */
object QuickPrefs {
    private const val FILE = "quick_prefs"
    private const val ONBOARDING = "onboarding_done"
    private const val VOLUME_KEYS = "volume_keys_control_tv"
    private const val IR_FALLBACK = "ir_fallback_enabled"

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun onboardingDone(c: Context): Boolean = prefs(c).getBoolean(ONBOARDING, false)
    fun setOnboardingDone(c: Context, done: Boolean = true) = prefs(c).edit().putBoolean(ONBOARDING, done).apply()

    /** Dùng phím âm lượng cứng của điện thoại để chỉnh âm lượng TV đang chọn. */
    fun volumeKeysControlTv(c: Context): Boolean = prefs(c).getBoolean(VOLUME_KEYS, false)
    fun setVolumeKeysControlTv(c: Context, on: Boolean) = prefs(c).edit().putBoolean(VOLUME_KEYS, on).apply()

    /** Tự dùng mắt hồng ngoại (nếu máy có) khi mất kênh Wi-Fi/LAN. */
    fun irFallbackEnabled(c: Context): Boolean = prefs(c).getBoolean(IR_FALLBACK, true)
    fun setIrFallbackEnabled(c: Context, on: Boolean) = prefs(c).edit().putBoolean(IR_FALLBACK, on).apply()
}
