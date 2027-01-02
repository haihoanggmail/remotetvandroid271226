package com.hch.remote.mirror

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display

data class MirrorStatus(
    val isMirroring: Boolean = false,
    val displayName: String = ""
)

object ScreenMirror {
    /** Mở thẳng danh sách TV của chức năng Cast / Smart View. @return false nếu máy không hỗ trợ mở trực tiếp. */
    fun openCastPicker(context: Context): Boolean = try {
        context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    /** Phát hiện màn hình trình chiếu không dây / Cast đang hoạt động (không cần quyền đặc biệt). */
    fun detectMirrorDisplay(context: Context): MirrorStatus {
        val dm = context.getSystemService(DisplayManager::class.java) ?: return MirrorStatus()
        val presentation = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            .firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }
        if (presentation != null) {
            return MirrorStatus(isMirroring = true, displayName = presentation.name.orEmpty().trim())
        }
        val external = dm.displays.firstOrNull {
            it.displayId != Display.DEFAULT_DISPLAY && (it.flags and Display.FLAG_PRIVATE) == 0
        }
        return if (external != null) {
            MirrorStatus(isMirroring = true, displayName = external.name.orEmpty().trim())
        } else {
            MirrorStatus()
        }
    }

    fun registerListener(
        context: Context,
        onChanged: (MirrorStatus) -> Unit
    ): DisplayManager.DisplayListener? {
        val dm = context.getSystemService(DisplayManager::class.java) ?: return null
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = onChanged(detectMirrorDisplay(context))
            override fun onDisplayRemoved(displayId: Int) = onChanged(detectMirrorDisplay(context))
            override fun onDisplayChanged(displayId: Int) = onChanged(detectMirrorDisplay(context))
        }
        dm.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onChanged(detectMirrorDisplay(context))
        return listener
    }

    fun unregisterListener(context: Context, listener: DisplayManager.DisplayListener?) {
        if (listener == null) return
        val dm = context.getSystemService(DisplayManager::class.java) ?: return
        runCatching { dm.unregisterDisplayListener(listener) }
    }
}
