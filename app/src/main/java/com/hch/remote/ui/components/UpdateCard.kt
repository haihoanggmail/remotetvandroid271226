package com.hch.remote.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hch.remote.data.AppLang
import com.hch.remote.data.Strings
import com.hch.remote.update.UpdateChecker
import com.hch.remote.update.UpdateResult
import kotlinx.coroutines.launch

@Composable
fun UpdateCard(lang: AppLang) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val current = remember { UpdateChecker.currentVersion(context) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<UpdateResult?>(null) }

    suspend fun runCheck() {
        busy = true
        result = UpdateChecker.check(context, lang)
        busy = false
    }

    val isConfigured = Strings.UPDATE_JSON_URL.isNotBlank()

    // Tự kiểm tra một lần khi mở màn Cài đặt (chỉ khi đã cấu hình link cập nhật).
    LaunchedEffect(isConfigured) { if (isConfigured) runCheck() }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                Strings.t(lang, "Phiên bản ${current.second} (${current.first})", "Version ${current.second} (${current.first})"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (!isConfigured) {
                Text(
                    Strings.t(
                        lang,
                        "Bản cập nhật sẽ được phân phối qua Google Play. Tính năng kiểm tra cập nhật trực tiếp hiện đang tắt do chưa gắn địa chỉ update.json (HTTPS).",
                        "Updates will be delivered through Google Play. Direct in-app update checking is currently disabled until an HTTPS update.json URL is configured."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val msg: String? = when (val r = result) {
                    null -> null
                    UpdateResult.NotConfigured -> null
                    UpdateResult.UpToDate -> Strings.t(lang, "Bạn đang dùng bản mới nhất.", "You are on the latest version.")
                    is UpdateResult.Available -> Strings.t(lang, "Có bản mới ${r.versionName}", "New version ${r.versionName} available") +
                        (if (r.notes.isNotBlank()) "\n${r.notes}" else "")
                    is UpdateResult.Error -> Strings.t(lang, "Không kiểm tra được: ${r.message}", "Update check failed: ${r.message}")
                }
                if (msg != null) Text(msg, style = MaterialTheme.typography.bodyMedium)

                val available = result as? UpdateResult.Available
                if (available != null) {
                    Button(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(available.url))) } },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(Strings.t(lang, "Tải bản cập nhật", "Download update")) }
                }
                OutlinedButton(
                    onClick = { scope.launch { runCheck() } },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) Strings.t(lang, "Đang kiểm tra...", "Checking...") else Strings.t(lang, "Kiểm tra cập nhật", "Check for updates")) }
            }
            if (Strings.PRIVACY_URL.startsWith("https://")) {
                TextButton(
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Strings.PRIVACY_URL))) } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(Strings.t(lang, "Chính sách quyền riêng tư", "Privacy policy")) }
            }
        }
    }
}

/** Mở Google Form góp ý / báo lỗi nếu đã cấu hình, hoặc dự phòng bằng ứng dụng email. */
fun openFeedback(context: Context, lang: AppLang) {
    if (Strings.FEEDBACK_URL.startsWith("https://") || Strings.FEEDBACK_URL.startsWith("http://")) {
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Strings.FEEDBACK_URL)))
        }.isSuccess
        if (!opened) {
            android.widget.Toast.makeText(
                context,
                Strings.t(lang, "Không mở được trình duyệt để gửi phản hồi", "Could not open browser for feedback"),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
        return
    }
    val (code, name) = UpdateChecker.currentVersion(context)
    val body = Strings.t(lang, "Mô tả vấn đề / góp ý:\n\n\n", "Describe the issue / feedback:\n\n\n") +
        "—\nApp: $name ($code)\nAndroid: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}"
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(Strings.SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, Strings.t(lang, "Góp ý / Báo lỗi - Remote TV", "Feedback / Bug report - Remote TV"))
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { context.startActivity(intent) }
}
