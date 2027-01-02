package com.hch.remote.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hch.remote.data.AppLang
import com.hch.remote.data.QuickPrefs
import com.hch.remote.data.Strings
import com.hch.remote.ir.IrBlasterManager

/** Hướng dẫn nhanh 4 bước, hiện một lần khi mở app lần đầu (và xem lại được trong Cài đặt). */
@Composable
fun OnboardingDialog(lang: AppLang, onFinish: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    val pages = listOf(
        Strings.t(lang, "Chào mừng bạn!", "Welcome!") to Strings.t(
            lang,
            "Biến điện thoại thành remote cho TV và TV box.\n\nĐiều kiện duy nhất: điện thoại và TV dùng chung một mạng Wi-Fi.",
            "Turn your phone into a remote for your TV and TV box.\n\nThe only requirement: phone and TV on the same Wi-Fi network."
        ),
        Strings.t(lang, "1. Thêm TV", "1. Add your TV") to Strings.t(
            lang,
            "Vào tab Thiết bị, bấm Quét LAN rồi Thêm & kết nối.\n\n• Android TV / FPT Play: nhập mã PIN đang hiện trên TV.\n• Samsung, LG: bấm Cho phép trên màn hình TV.\n• Sony: cần bật IP Control và đặt mã 0000.",
            "Open the Devices tab, tap Scan LAN then Add & connect.\n\n• Android TV / FPT Play: enter the PIN shown on the TV.\n• Samsung, LG: tap Allow on the TV screen.\n• Sony: turn on IP Control and set the key to 0000."
        ),
        Strings.t(lang, "2. Điều khiển và phát", "2. Control and cast") to Strings.t(
            lang,
            "Tab Remote để bấm phím, gõ chữ, nói để tìm kiếm.\nTab Media để phát ảnh, video, nhạc lên TV.\nBấm biểu tượng Cast trên thanh xanh để chiếu cả màn hình điện thoại.",
            "Use the Remote tab for keys, typing and voice search.\nUse the Media tab to play photos, videos and music on the TV.\nTap the Cast icon on the top bar to mirror your phone screen."
        ),
        Strings.t(lang, "3. Mẹo hay", "3. Handy tips") to Strings.t(
            lang,
            "• Đang xem YouTube hay Chrome: bấm Chia sẻ rồi chọn app này để mở trên TV.\n• TV đổi IP Wi-Fi? Quét LAN lại, app sẽ tự ghép lại chứng chỉ cũ.\n• Mất kết nối? Bấm Chẩn đoán trên banner đỏ, app sẽ nói rõ nguyên nhân.",
            "• In YouTube or Chrome, tap Share and pick this app to open it on the TV.\n• TV IP changed? Scan LAN again and the app re-links your saved pairing.\n• Disconnected? Tap Diagnose on the red banner for the exact cause."
        )
    )
    val last = page == pages.lastIndex

    AlertDialog(
        onDismissRequest = onFinish,
        title = { Text(pages[page].first) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(pages[page].second)
                Text("${page + 1}/${pages.size}", style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (last) onFinish() else page += 1 }) {
                Text(if (last) Strings.t(lang, "Bắt đầu", "Get started") else Strings.t(lang, "Tiếp", "Next"))
            }
        },
        dismissButton = { TextButton(onClick = onFinish) { Text(Strings.t(lang, "Bỏ qua", "Skip")) } }
    )
}

/** Tự hiện hướng dẫn đúng một lần ở lần mở app đầu tiên. */
@Composable
fun OnboardingGate(lang: AppLang) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(!QuickPrefs.onboardingDone(context)) }
    if (show) {
        OnboardingDialog(lang) {
            QuickPrefs.setOnboardingDone(context)
            show = false
        }
    }
}

/** Thẻ trong Cài đặt: bật phím âm lượng điều khiển TV, xem lại hướng dẫn. */
@Composable
fun QuickOptionsCard(lang: AppLang) {
    val context = LocalContext.current
    val hasIr = remember { IrBlasterManager(context).hasIrEmitter }
    var volumeKeys by remember { mutableStateOf(QuickPrefs.volumeKeysControlTv(context)) }
    var irFallback by remember { mutableStateOf(hasIr && QuickPrefs.irFallbackEnabled(context)) }
    var showGuide by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        Strings.t(lang, "Phím âm lượng điều khiển TV", "Volume keys control the TV"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        Strings.t(
                            lang,
                            "Khi mở app và đã chọn TV, phím tăng giảm âm lượng của điện thoại sẽ chỉnh âm lượng TV.",
                            "While the app is open with a TV selected, the phone's volume keys change the TV volume."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(checked = volumeKeys, onCheckedChange = {
                    volumeKeys = it
                    QuickPrefs.setVolumeKeysControlTv(context, it)
                })
            }
            if (hasIr) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            Strings.t(lang, "Dự phòng hồng ngoại (IR)", "Infrared (IR) fallback"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            Strings.t(
                                lang,
                                "Tự gửi lệnh qua mắt IR khi mất kết nối Wi-Fi (không áp dụng cho nút Nguồn).",
                                "Send supported keys over IR when Wi-Fi drops (Power toggle is never auto-fallback)."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(checked = irFallback, onCheckedChange = {
                        irFallback = it
                        QuickPrefs.setIrFallbackEnabled(context, it)
                    })
                }
            } else {
                Text(
                    Strings.t(
                        lang,
                        "Không có mắt hồng ngoại (IR) — chỉ dùng Wi-Fi/LAN.",
                        "No IR blaster on this phone — Wi-Fi/LAN only."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = { showGuide = true }, modifier = Modifier.fillMaxWidth()) {
                Text(Strings.t(lang, "Xem lại hướng dẫn sử dụng", "View the quick guide again"))
            }
        }
    }
    if (showGuide) OnboardingDialog(lang) { showGuide = false }
}
