package com.hch.remote.data

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Calendar

/** Quy tắc khóa theo giờ cho MỘT TV / TV box. days: "0123456" (Thứ 2 = 0 ... Chủ nhật = 6). */
data class DeviceLockRule(
    val deviceId: Int,
    val enabled: Boolean = false,
    val start: String = "21:00",
    val end: String = "06:00",
    val days: String = "0123456",
    val autoOff: Boolean = false,
    val message: String = ""
)

object DeviceLockLogic {

    fun toMinutes(hhmm: String): Int? {
        val p = hhmm.trim().split(":")
        if (p.size != 2) return null
        val h = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    /**
     * dayMon0: 0 = Thứ 2 ... 6 = Chủ nhật. Khung giờ có thể qua nửa đêm (vd 21:00 → 06:00);
     * phần sau nửa đêm tính theo ngày bắt đầu khung giờ đó.
     */
    fun isLocked(rule: DeviceLockRule, dayMon0: Int, minuteOfDay: Int): Boolean {
        if (!rule.enabled) return false
        val s = toMinutes(rule.start) ?: return false
        val e = toMinutes(rule.end) ?: return false
        if (s == e) return false
        val today = dayMon0.toString() in rule.days
        val yesterday = ((dayMon0 + 6) % 7).toString() in rule.days
        return if (s < e) {
            today && minuteOfDay >= s && minuteOfDay < e
        } else {
            (today && minuteOfDay >= s) || (yesterday && minuteOfDay < e)
        }
    }

    fun isLockedNow(rule: DeviceLockRule, cal: Calendar = Calendar.getInstance()): Boolean {
        val dayMon0 = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return isLocked(rule, dayMon0, minute)
    }

    /** Trả về thông báo lỗi tiếng Việt/Anh nếu cấu hình sai, hoặc null nếu hợp lệ. */
    fun validate(rule: DeviceLockRule, lang: AppLang): String? {
        if (toMinutes(rule.start) == null || toMinutes(rule.end) == null)
            return Strings.t(lang, "Giờ không hợp lệ", "Invalid time")
        if (rule.start == rule.end)
            return Strings.t(lang, "Giờ bắt đầu và giờ kết thúc không được trùng nhau", "Start and end times must differ")
        if (rule.days.isEmpty())
            return Strings.t(lang, "Hãy chọn ít nhất một ngày", "Pick at least one day")
        return null
    }

    fun daysLabel(days: String, lang: AppLang): String {
        if (days.length == 7) return Strings.t(lang, "mọi ngày", "every day")
        val names = listOf("T2", "T3", "T4", "T5", "T6", "T7", Strings.t(lang, "CN", "Sun"))
        return days.mapNotNull { c -> c.digitToIntOrNull()?.let { names.getOrNull(it) } }.joinToString(" ")
    }

    // ----- lưu trữ dạng văn bản: mỗi quy tắc một dòng -----
    fun encode(rules: List<DeviceLockRule>): String = rules.joinToString("\n") { r ->
        listOf(
            r.deviceId.toString(), if (r.enabled) "1" else "0", r.start, r.end, r.days,
            if (r.autoOff) "1" else "0", URLEncoder.encode(r.message, "UTF-8")
        ).joinToString("|")
    }

    fun decode(text: String): List<DeviceLockRule> = text.lines().mapNotNull { line ->
        val p = line.split("|")
        if (p.size < 7) return@mapNotNull null
        val id = p[0].toIntOrNull() ?: return@mapNotNull null
        DeviceLockRule(
            deviceId = id,
            enabled = p[1] == "1",
            start = p[2],
            end = p[3],
            days = p[4].filter { it in '0'..'6' },
            autoOff = p[5] == "1",
            message = runCatching { URLDecoder.decode(p[6], "UTF-8") }.getOrDefault("")
        )
    }
}
