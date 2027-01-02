package com.hch.remote.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hch.remote.data.AppLang
import com.hch.remote.data.Strings
import com.hch.remote.mirror.RotationControl
import com.hch.remote.ui.theme.LocalAppPalette
import com.hch.remote.ui.theme.StatusConnected
import com.hch.remote.ui.theme.StatusError
import com.hch.remote.ui.theme.StatusUnknown

/**
 * Chiếu nguyên màn hình điện thoại lên TV bằng tính năng Cast / Smart View có sẵn của máy
 * (độ trễ thấp, có cả âm thanh). TV / box phải hỗ trợ Google Cast (FPT Play Box, Chromecast, Android TV...).
 */
@Composable
fun ScreenMirrorCard(
    lang: AppLang,
    isMirroring: Boolean = false,
    mirrorLabel: String = "",
    onStopMirroring: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    var showHelp by remember { mutableStateOf(false) }
    var rotationInfo by remember { mutableStateOf<String?>(null) }

    fun openRotationSettings() {
        val opened = runCatching {
            context.startActivity(RotationControl.openDisplaySettingsIntent())
        }.isSuccess
        rotationInfo = if (opened) {
            Strings.t(
                lang,
                "Bật \"Tự động xoay\" rồi xoay ngang điện thoại khi xem video / game để hình lấp đầy TV.",
                "Enable \"Auto-rotate\" and turn your phone sideways during video / games to fill the TV."
            )
        } else {
            Strings.t(
                lang,
                "Vuốt từ trên xuống và bật Tự động xoay trong Cài đặt nhanh.",
                "Swipe down and toggle Auto-rotate in Quick Settings."
            )
        }
    }

    fun startMirroring() {
        if (!com.hch.remote.mirror.ScreenMirror.openCastPicker(context)) showHelp = true
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    Strings.t(lang, "Chiếu màn hình điện thoại", "Mirror phone screen"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isMirroring) {
                        StatusConnected.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
                    } else {
                        StatusUnknown.copy(alpha = 0.14f)
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isMirroring) StatusConnected else StatusUnknown)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isMirroring) {
                                Strings.t(lang, "Đang chiếu", "Casting")
                            } else {
                                Strings.t(lang, "Chưa chiếu", "Idle")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMirroring) {
                                if (palette.isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
            if (isMirroring && mirrorLabel.isNotBlank()) {
                Text(
                    text = Strings.t(lang, "Đang phát lên: $mirrorLabel", "Casting to: $mirrorLabel"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (palette.isDark) Color(0xFF86EFAC) else Color(0xFF15803D),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                Strings.t(
                    lang,
                    "Chiếu toàn bộ màn hình và âm thanh lên TV / Box. Điện thoại và TV cần chung Wi-Fi.",
                    "Cast your whole screen and audio to the TV / box. Phone and TV must be on the same Wi-Fi."
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            if (isMirroring) {
                Button(
                    onClick = onStopMirroring,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusError,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stop_mirror_btn")
                ) {
                    Icon(Icons.Rounded.StopScreenShare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.t(lang, "Tắt chiếu màn hình", "Stop mirroring"))
                }
                OutlinedButton(
                    onClick = { startMirroring() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("switch_mirror_btn")
                ) {
                    Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.t(lang, "Mở cài đặt Cast / Đổi TV", "Open Cast settings / Switch TV"))
                }
            } else {
                Button(
                    onClick = { startMirroring() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_mirror_btn")
                ) {
                    Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.t(lang, "Chiếu màn hình lên TV", "Mirror screen to TV"))
                }
            }

            OutlinedButton(onClick = { openRotationSettings() }, modifier = Modifier.fillMaxWidth()) {
                Text(Strings.t(lang, "Xoay màn hình ngang (Cài đặt hiển thị)", "Landscape rotation (Display settings)"))
            }
            Text(
                rotationInfo ?: Strings.t(
                    lang,
                    "Bật tự động xoay trong Cài đặt nhanh rồi xoay ngang để hình lấp đầy TV (không cần quyền sửa cài đặt hệ thống).",
                    "Turn on Auto-rotate in Quick Settings and rotate sideways to fill the TV (no WRITE_SETTINGS permission required)."
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("OK") } },
            title = { Text(Strings.t(lang, "Chiếu màn hình thủ công", "Mirror manually")) },
            text = {
                Text(
                    Strings.t(
                        lang,
                        "Máy bạn không mở được màn hình Cast trực tiếp.\n\n1. Vuốt từ trên xuống để mở bảng điều khiển nhanh.\n2. Chọn Cast / Smart View / Phản chiếu màn hình (có thể cần vuốt sang trang kế hoặc bấm nút sửa).\n3. Chọn TV / Box của bạn và bấm Bắt đầu.",
                        "Your phone can't open the Cast screen directly.\n\n1. Swipe down to open Quick Settings.\n2. Tap Cast / Smart View / Screen mirroring (you may need to swipe or edit the tiles).\n3. Pick your TV / box and tap Start."
                    )
                )
            }
        )
    }
}
