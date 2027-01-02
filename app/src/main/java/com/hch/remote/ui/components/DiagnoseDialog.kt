package com.hch.remote.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hch.remote.data.AppLang
import com.hch.remote.data.Strings
import com.hch.remote.data.TvDevice
import com.hch.remote.diagnostics.ConnectionDiagnostics
import com.hch.remote.diagnostics.DiagLevel
import com.hch.remote.diagnostics.DiagStep

/** Hộp thoại "Chẩn đoán kết nối": chạy kiểm tra từng bước và giải thích nguyên nhân bằng ngôn ngữ dễ hiểu. */
@Composable
fun DiagnoseDialog(lang: AppLang, device: TvDevice, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var steps by remember { mutableStateOf<List<DiagStep>?>(null) }
    LaunchedEffect(device.id) { steps = ConnectionDiagnostics.run(context, device, lang) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(lang, "Chẩn đoán: ${device.name}", "Diagnose: ${device.name}")) },
        text = {
            val list = steps
            if (list == null) {
                Text(Strings.t(lang, "Đang kiểm tra...", "Checking..."))
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(ConnectionDiagnostics.summary(list, lang), fontWeight = FontWeight.Bold)
                    list.forEach { s ->
                        val icon = when (s.level) {
                            DiagLevel.OK -> "✅"
                            DiagLevel.WARN -> "⚠️"
                            DiagLevel.FAIL -> "❌"
                        }
                        Column {
                            Text("$icon ${s.title}", fontWeight = FontWeight.SemiBold)
                            if (s.detail.isNotBlank()) Text(s.detail, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(Strings.t(lang, "Đóng", "Close")) } },
        dismissButton = {
            val list = steps
            if (list != null) {
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, ConnectionDiagnostics.asText(device, list, lang))
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, null)) }
                }) { Text(Strings.t(lang, "Gửi cho hỗ trợ", "Send to support")) }
            }
        }
    )
}
