package com.hch.remote.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hch.remote.MainUiState
import com.hch.remote.R
import com.hch.remote.data.AppLang
import com.hch.remote.data.RemoteLayout
import com.hch.remote.data.RemoteSkin
import com.hch.remote.data.Strings
import com.hch.remote.data.ThemeMode
import com.hch.remote.ui.theme.JetBrainsMono

@Composable
fun SettingsHelpScreen(
    state: MainUiState,
    onSelectLanguage: (AppLang) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectSkin: (RemoteSkin) -> Unit,
    onSelectLayout: (RemoteLayout) -> Unit,
    onBackupConfig: () -> Unit,
    onRestoreConfig: () -> Unit,
    onExportApk: () -> Unit,
    onShareApk: () -> Unit
) {
    val lang = state.prefs.lang
    val context = LocalContext.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        val scroll = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.hch.remote.ui.components.UpdateCard(lang = lang)
                        com.hch.remote.ui.components.QuickOptionsCard(lang = lang)
                        ApkExportCard(
                            lang = lang,
                            onExportApk = onExportApk,
                            onShareApk = onShareApk
                        )
                        PreferencesCard(
                            state = state,
                            lang = lang,
                            onSelectLanguage = onSelectLanguage,
                            onSelectTheme = onSelectTheme,
                            onSelectSkin = onSelectSkin,
                            onSelectLayout = onSelectLayout
                        )
                        BackupRestoreCard(
                            lang = lang,
                            onBackupConfig = onBackupConfig,
                            onRestoreConfig = onRestoreConfig
                        )
                        NetworkInfoCard(state = state, lang = lang)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GuideAndTermsCard(
                            lang = lang,
                            onOpenFeedback = { com.hch.remote.ui.components.openFeedback(context, lang) }
                        )
                    }
                }
            } else {
                com.hch.remote.ui.components.UpdateCard(lang = lang)
                com.hch.remote.ui.components.QuickOptionsCard(lang = lang)
                ApkExportCard(
                    lang = lang,
                    onExportApk = onExportApk,
                    onShareApk = onShareApk
                )
                PreferencesCard(
                    state = state,
                    lang = lang,
                    onSelectLanguage = onSelectLanguage,
                    onSelectTheme = onSelectTheme,
                    onSelectSkin = onSelectSkin,
                    onSelectLayout = onSelectLayout
                )
                BackupRestoreCard(
                    lang = lang,
                    onBackupConfig = onBackupConfig,
                    onRestoreConfig = onRestoreConfig
                )
                NetworkInfoCard(state = state, lang = lang)
                GuideAndTermsCard(
                    lang = lang,
                    onOpenFeedback = { com.hch.remote.ui.components.openFeedback(context, lang) }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesCard(
    state: MainUiState,
    lang: AppLang,
    onSelectLanguage: (AppLang) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectSkin: (RemoteSkin) -> Unit,
    onSelectLayout: (RemoteLayout) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.hch_logo),
                    contentDescription = "HCH Remote",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(3.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "HCH Remote",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val verCtx = androidx.compose.ui.platform.LocalContext.current
                    val verName = androidx.compose.runtime.remember(verCtx) {
                        com.hch.remote.update.UpdateChecker.currentVersion(verCtx).second
                    }
                    Text(
                        text = Strings.t(lang, "Phiên bản $verName • Chỉ chạy mạng LAN nội bộ", "Version $verName • LAN-only"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            // Language
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(Strings.t(lang, "Ngôn ngữ", "Language"), fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.prefs.lang == AppLang.VI,
                    onClick = { onSelectLanguage(AppLang.VI) },
                    label = { Text("Tiếng Việt") },
                    modifier = Modifier.testTag("settings_lang_vi")
                )
                FilterChip(
                    selected = state.prefs.lang == AppLang.EN,
                    onClick = { onSelectLanguage(AppLang.EN) },
                    label = { Text("English") },
                    modifier = Modifier.testTag("settings_lang_en")
                )
            }

            // Theme
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(Strings.t(lang, "Giao diện", "Theme"), fontWeight = FontWeight.SemiBold)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.prefs.themeMode == mode,
                        onClick = { onSelectTheme(mode) },
                        leadingIcon = {
                            com.hch.remote.ui.components.ThemeModeSwatch(mode = mode)
                        },
                        label = { Text(Strings.themeLabel(lang, mode)) },
                        modifier = Modifier.testTag("settings_theme_${mode.id}")
                    )
                }
            }

            // Remote skin & layout
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SettingsRemote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(Strings.t(lang, "Kiểu remote", "Remote appearance"), fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.prefs.remoteSkin == RemoteSkin.BLACK,
                    onClick = { onSelectSkin(RemoteSkin.BLACK) },
                    label = { Text(Strings.t(lang, "Vỏ đen", "Black")) },
                    modifier = Modifier.testTag("settings_skin_black")
                )
                FilterChip(
                    selected = state.prefs.remoteSkin == RemoteSkin.GREY,
                    onClick = { onSelectSkin(RemoteSkin.GREY) },
                    label = { Text(Strings.t(lang, "Vỏ xám", "Grey")) },
                    modifier = Modifier.testTag("settings_skin_grey")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = state.prefs.remoteLayout == RemoteLayout.AUTO,
                    onClick = { onSelectLayout(RemoteLayout.AUTO) },
                    label = { Text(Strings.t(lang, "Bố cục: Tự động", "Layout: Auto")) }
                )
                FilterChip(
                    selected = state.prefs.remoteLayout == RemoteLayout.FPT,
                    onClick = { onSelectLayout(RemoteLayout.FPT) },
                    label = { Text("Android TV / Box") }
                )
                FilterChip(
                    selected = state.prefs.remoteLayout == RemoteLayout.TCL,
                    onClick = { onSelectLayout(RemoteLayout.TCL) },
                    label = { Text(Strings.t(lang, "Smart TV đời cũ", "Legacy Smart TV")) }
                )
            }
        }
    }
}

@Composable
private fun BackupRestoreCard(
    lang: AppLang,
    onBackupConfig: () -> Unit,
    onRestoreConfig: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Strings.t(lang, "Sao lưu & Khôi phục cấu hình", "Backup & Restore"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = Strings.t(
                    lang,
                    "Xuất/nhập danh sách TV, nhóm, lối tắt, kênh, kịch bản và lịch hẹn ra tệp JSON. Không bao gồm chứng chỉ ghép nối hay mã PIN (bảo vệ bởi Android Keystore).",
                    "Export or import saved TVs, groups, shortcuts, channels, scenes, and schedules as JSON. Pairing keys and PIN hashes are excluded for Android Keystore security."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onBackupConfig,
                    modifier = Modifier.weight(1f).testTag("settings_backup_button")
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Strings.t(lang, "Sao lưu", "Backup"))
                }
                OutlinedButton(
                    onClick = onRestoreConfig,
                    modifier = Modifier.weight(1f).testTag("settings_restore_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Strings.t(lang, "Khôi phục", "Restore"))
                }
            }
        }
    }
}

@Composable
private fun ApkExportCard(
    lang: AppLang,
    onExportApk: () -> Unit,
    onShareApk: () -> Unit
) {
    val context = LocalContext.current
    val apkSizeMb = androidx.compose.runtime.remember {
        runCatching {
            val f = java.io.File(context.applicationInfo.sourceDir)
            if (f.exists()) "%.1f MB".format(java.util.Locale.US, f.length() / (1024.0 * 1024.0)) else ""
        }.getOrDefault("")
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.t(lang, "Tải file .apk cài cho điện thoại", "Download .apk for Android"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    val apkVerName = androidx.compose.runtime.remember(context) {
                        com.hch.remote.update.UpdateChecker.currentVersion(context).second
                    }
                    if (apkSizeMb.isNotEmpty()) {
                        Text(
                            text = "HCH-Remote-v$apkVerName.apk • $apkSizeMb",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            Text(
                text = Strings.t(
                    lang,
                    "Lưu hoặc chia sẻ trực tiếp file cài đặt .apk của ứng dụng này để cài lên điện thoại Android khác.",
                    "Save or share this app's .apk installer directly to install on another Android phone."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onExportApk,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_export_apk_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Strings.t(lang, "Tải file .apk", "Save .apk"))
                }
                OutlinedButton(
                    onClick = onShareApk,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_share_apk_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Strings.t(lang, "Chia sẻ .apk", "Share .apk"))
                }
            }
        }
    }
}

@Composable
private fun NetworkInfoCard(
    state: MainUiState,
    lang: AppLang
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Router, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Strings.t(lang, "Thông tin mạng LAN", "Local network info"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = Strings.t(lang, "IP điện thoại: ", "Device IP: ") + state.primaryLocalIp.ifBlank { "—" },
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)
            )
            Text(
                text = Strings.t(lang, "Dải mạng LAN: ", "LAN subnets: ") +
                    state.localNetworks.joinToString(", ").ifBlank { "—" },
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Strings.t(
                    lang,
                    "Mọi kết nối đều giới hạn trong IPv4 riêng (10.x, 172.16–31.x, 192.168.x).",
                    "All TV traffic is strictly restricted to private RFC1918 IPv4 addresses."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GuideAndTermsCard(
    lang: AppLang,
    onOpenFeedback: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Strings.t(lang, "Hướng dẫn nhanh", "Quick Guide"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            val guideItems = if (lang == AppLang.EN) listOf(
                "1. Connect phone and TV / TV Box to the same Wi-Fi network.",
                "2. Open Devices → Scan LAN for tiered discovery (mDNS/cached IP → SSDP → IP sweep).",
                "3. Android TV Remote v2: tap Pair and enter the 6-character code shown on the TV.",
                "4. Samsung Tizen, LG webOS, Roku ECP, and Sony Bravia IP Control are available as Beta drivers.",
                "5. Use Media to stream local photos, videos, or audio directly to Cast-enabled TVs.",
                "6. If a TV changes IP via DHCP, scan again to automatically relink its saved pairing."
            ) else listOf(
                "1. Kết nối điện thoại và TV / Box vào cùng mạng Wi-Fi nội bộ.",
                "2. Vào mục Thiết bị → Quét LAN theo tầng (cache/mDNS → SSDP/UPnP → quét dải IP).",
                "3. Với Android TV Remote v2, bấm Ghép nối và nhập mã 6 ký tự trên màn hình TV.",
                "4. Driver Samsung Tizen, LG webOS, Roku ECP và Sony Bravia hiện ở trạng thái Beta.",
                "5. Dùng mục Media để chiếu ảnh, video hoặc nhạc từ điện thoại lên TV/Chromecast.",
                "6. Khi TV đổi IP (DHCP), hãy quét lại LAN để tự ghép lại chứng chỉ đã lưu."
            )
            guideItems.forEach { line ->
                Text(text = line, style = MaterialTheme.typography.bodyMedium)
            }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Strings.t(lang, "Giới hạn & rủi ro đã biết", "Known limitations & risks"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            val limits = if (lang == AppLang.EN) listOf(
                "• Android TV Remote v2 is unofficial; OEM firmware updates may change behavior.",
                "• Samsung, LG, Roku, Sony and TCL Legacy drivers are Beta — verify on your TV model.",
                "• IR fallback only appears on phones with a hardware IR blaster and never toggles Power blindly.",
                "• Public Play builds disable device-lock enforcement by default."
            ) else listOf(
                "• Android TV Remote v2 không có tài liệu chính thức, hãng có thể thay đổi sau bản cập nhật.",
                "• Driver Samsung, LG, Roku, Sony và TCL Legacy ở mức Beta — cần kiểm chứng theo đời TV.",
                "• Kênh hồng ngoại (IR) chỉ bật trên máy có mắt IR và không bao giờ tự gửi lại nút Nguồn.",
                "• Bản Google Play công khai tắt mặc định tính năng khóa thiết bị từ xa."
            )
            limits.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Strings.t(lang, "Chính sách quyền riêng tư", "Privacy Policy"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = Strings.t(
                        lang,
                        "• Không cần tài khoản, không thu thập hay gửi dữ liệu ra máy chủ bên ngoài.\n• Mọi kết nối TV giới hạn trong IPv4 mạng riêng (10.x, 172.16–31.x, 192.168.x); tên miền công khai bắt buộc HTTPS.\n• Chứng chỉ ghép nối TLS được lưu riêng theo từng TV và mã hóa qua Android Keystore.\n• Nhật ký không bao giờ lưu mã PIN ghép nối.\n• Quyền sử dụng: Mạng LAN (tìm & điều khiển TV), Micro (giọng nói), Thông báo (dịch vụ phát media), Hồng ngoại IR (tùy chọn nếu máy có phần cứng).",
                        "• No account required; zero data is collected or sent to external servers.\n• All TV traffic is restricted to private RFC1918 LAN IPv4 addresses; public domains require HTTPS.\n• TLS pairing certificates are isolated per TV and encrypted via Android Keystore.\n• Logs never record pairing PIN codes.\n• Permissions: Local network (TV discovery & control), Microphone (voice commands), Notifications (media cast status), IR blaster (optional if supported by hardware)."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Button(
                onClick = onOpenFeedback,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_feedback_button")
            ) {
                Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(Strings.t(lang, "Gửi góp ý / Báo lỗi", "Send Feedback / Report Issue"))
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}
