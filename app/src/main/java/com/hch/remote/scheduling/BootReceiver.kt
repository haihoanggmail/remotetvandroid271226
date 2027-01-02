package com.hch.remote.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Sau khi khởi động lại điện thoại (hoặc cập nhật app) tự bật lại báo thức nền: lịch hẹn và khóa giờ theo TV. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ScheduleAlarmHelper.scheduleNextAlarm(context.applicationContext)
        }
    }
}
