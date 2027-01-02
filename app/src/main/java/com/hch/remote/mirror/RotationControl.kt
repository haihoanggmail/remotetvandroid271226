package com.hch.remote.mirror

import android.content.Context
import android.content.Intent
import android.provider.Settings

enum class ScreenRotationMode { AUTO, LANDSCAPE, PORTRAIT }

/**
 * Play-policy safe rotation helper.
 * WRITE_SETTINGS was removed from the public Play manifest to avoid restricted-permission rejection;
 * instead, the app directs users to system Display / Quick Settings rotation controls.
 */
object RotationControl {
    fun canWrite(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false

    fun openDisplaySettingsIntent(): Intent =
        Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun apply(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") mode: ScreenRotationMode): Boolean = false
}
