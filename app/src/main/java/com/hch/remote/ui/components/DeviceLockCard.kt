package com.hch.remote.ui.components

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hch.remote.data.AppLang
import com.hch.remote.data.DeviceLockLogic
import com.hch.remote.data.DeviceLockRule
import com.hch.remote.data.DeviceLockStore
import com.hch.remote.data.DeviceMode
import com.hch.remote.data.LocalDatabase
import com.hch.remote.data.Strings
import com.hch.remote.data.TvDevice
import com.hch.remote.lock.LockEnforcer
import com.hch.remote.scheduling.ScheduleAlarmHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Khóa giờ riêng cho từng TV / TV box, hiện thông báo lớn có hình trên màn hình TV khi đến giờ khóa. */
@Composable
fun DeviceLockCard(lang: AppLang, devices: List<TvDevice>) {
    val context = LocalContext.current
    val store = remember { DeviceLockStore(context) }
    val db = remember { LocalDatabase(context) }
    var version by remember { mutableStateOf(0) }
    var tick by remember { mutableStateOf(0) }
    var pinFor by remember { mutableStateOf<TvDevice?>(null) }
    var editing by remember { mutableStateOf<TvDevice?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            tick += 1
        }
    }
    val rules = remember(version) { store.all().associateBy { it.deviceId } }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                Strings.t(lang, "Khóa giờ theo từng TV", "Lock hours per TV"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                Strings.t(
                    lang,
                    "Mỗi TV một khung giờ khóa riêng. Đến giờ, TV hiện thông báo lớn có hình ổ khóa (qua Google Cast) và có thể tự tắt. Điện thoại này cần ở nhà, nối Wi-Fi và để app chạy nền. Không chặn được remote vật lý của TV.",
                    "Each TV gets its own lock hours. When locked, the TV shows a big notice with a padlock (via Google Cast) and can switch off. This phone must stay home on Wi-Fi with the app allowed to run in the background. It cannot block the TV's own physical remote."
                ),
                style = MaterialTheme.typography.bodySmall
            )
            if (devices.isEmpty()) {
                Text(Strings.t(lang, "Chưa có TV nào. Hãy thêm TV ở tab Thiết bị.", "No TVs yet. Add one in the Devices tab."))
            }
            devices.forEach { d ->
                val rule = rules[d.id] ?: DeviceLockRule(d.id)
                val lockedNow = remember(tick, version) { DeviceLockLogic.isLockedNow(rule) }
                val supported = LockEnforcer.supports(d.mode)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(d.name, fontWeight = FontWeight.SemiBold)
                        val summary = when {
                            !supported -> Strings.t(lang, "Chưa hỗ trợ loại TV này (cần Android TV hoặc có Google Cast)", "Not supported for this TV type (needs Android TV or Google Cast)")
                            !rule.enabled -> Strings.t(lang, "Chưa bật khóa", "Lock is off")
                            else -> Strings.t(lang, "Khóa ", "Locked ") + "${rule.start}–${rule.end} • " +
                                DeviceLockLogic.daysLabel(rule.days, lang) + (if (lockedNow) "  🔒 " + Strings.t(lang, "ĐANG KHÓA", "LOCKED NOW") else "")
                        }
                        Text(summary, style = MaterialTheme.typography.bodySmall)
                    }
                    if (supported) {
                        OutlinedButton(onClick = {
                            if (db.hasParentalPin()) pinFor = d else editing = d
                        }) { Text(Strings.t(lang, "Cài đặt", "Set up")) }
                    }
                }
            }
            if (!db.hasParentalPin()) {
                Text(
                    Strings.t(
                        lang,
                        "Gợi ý: hãy đặt mã PIN phụ huynh ở thẻ Khóa trẻ em để trẻ không tự sửa được giờ khóa.",
                        "Tip: set a parental PIN in the Parental lock card so kids cannot change these hours."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    pinFor?.let { d ->
        PinPromptDialog(
            lang = lang,
            title = Strings.t(lang, "Nhập PIN phụ huynh", "Enter parental PIN"),
            onConfirm = { pin ->
                if (db.verifyParentalPin(pin)) {
                    pinFor = null
                    editing = d
                } else {
                    Toast.makeText(context, Strings.t(lang, "Sai mã PIN", "Wrong PIN"), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { pinFor = null }
        )
    }

    editing?.let { d ->
        LockEditorDialog(lang, d, store.get(d.id)) { saved ->
            if (saved != null) {
                store.save(saved)
                ScheduleAlarmHelper.scheduleNextAlarm(context)
                version += 1
                Toast.makeText(context, Strings.t(lang, "Đã lưu giờ khóa", "Lock hours saved"), Toast.LENGTH_SHORT).show()
            }
            editing = null
        }
    }
}

@Composable
private fun LockEditorDialog(lang: AppLang, device: TvDevice, initial: DeviceLockRule, onClose: (DeviceLockRule?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(initial.enabled) }
    var start by remember { mutableStateOf(initial.start) }
    var end by remember { mutableStateOf(initial.end) }
    var days by remember { mutableStateOf(initial.days) }
    var message by remember { mutableStateOf(initial.message) }
    var autoOff by remember { mutableStateOf(initial.autoOff) }
    var error by remember { mutableStateOf("") }
    var previewing by remember { mutableStateOf(false) }

    fun current() = DeviceLockRule(
        deviceId = device.id,
        enabled = enabled,
        start = start,
        end = end,
        days = days,
        autoOff = autoOff && device.mode == DeviceMode.REMOTE,
        message = message.trim()
    )

    fun pickTime(value: String, onPicked: (String) -> Unit) {
        val minutes = DeviceLockLogic.toMinutes(value) ?: 0
        TimePickerDialog(context, { _, h, m -> onPicked("%02d:%02d".format(h, m)) }, minutes / 60, minutes % 60, true).show()
    }

    val dayLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", Strings.t(lang, "CN", "Su"))

    AlertDialog(
        onDismissRequest = { onClose(null) },
        title = { Text(Strings.t(lang, "Khóa giờ: ${device.name}", "Lock hours: ${device.name}")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Strings.t(lang, "Bật khóa cho TV này", "Lock this TV"), modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Text(Strings.t(lang, "Khung giờ khóa", "Lock hours"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { pickTime(start) { start = it } }, modifier = Modifier.weight(1f)) {
                        Text(Strings.t(lang, "Từ $start", "From $start"))
                    }
                    OutlinedButton(onClick = { pickTime(end) { end = it } }, modifier = Modifier.weight(1f)) {
                        Text(Strings.t(lang, "Đến $end", "To $end"))
                    }
                }
                Text(
                    Strings.t(lang, "Có thể qua nửa đêm, ví dụ 21:00 đến 06:00.", "May cross midnight, e.g. 21:00 to 06:00."),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(Strings.t(lang, "Áp dụng cho các ngày", "Days"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    dayLabels.forEachIndexed { i, label ->
                        val on = i.toString() in days
                        val toggle = {
                            days = if (on) days.replace(i.toString(), "")
                            else (days + i.toString()).toCharArray().sorted().joinToString("")
                        }
                        if (on) {
                            Button(onClick = toggle, modifier = Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) {
                                Text(label, maxLines = 1)
                            }
                        } else {
                            OutlinedButton(onClick = toggle, modifier = Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(120) },
                    label = { Text(Strings.t(lang, "Lời nhắn hiện trên TV (không bắt buộc)", "Message shown on the TV (optional)")) },
                    placeholder = { Text(Strings.t(lang, "Đã đến giờ nghỉ ngơi. Hãy tắt TV nhé!", "Time to rest. Please turn the TV off!")) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (device.mode == DeviceMode.REMOTE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(Strings.t(lang, "Tự tắt TV khi đến giờ khóa", "Switch the TV off when locked"), fontWeight = FontWeight.SemiBold)
                            Text(
                                Strings.t(lang, "Hiện thông báo vài giây rồi tắt. Mở lại thì tắt tiếp.", "Shows the notice for a few seconds, then switches off. Turned on again, it switches off again."),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(checked = autoOff, onCheckedChange = { autoOff = it })
                    }
                }
                OutlinedButton(
                    onClick = {
                        error = ""
                        scope.launch {
                            previewing = true
                            error = try {
                                LockEnforcer.preview(context, current(), device)
                                ""
                            } catch (e: Exception) {
                                Strings.t(lang, "Không gửi được lên TV: ", "Could not reach the TV: ") + (e.message ?: e.javaClass.simpleName)
                            }
                            previewing = false
                        }
                    },
                    enabled = !previewing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (previewing) Strings.t(lang, "Đang hiện trên TV (10 giây)...", "Showing on the TV (10 s)...")
                        else Strings.t(lang, "Xem thử trên TV", "Preview on the TV")
                    )
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val rule = current()
                val problem = DeviceLockLogic.validate(rule, lang)
                if (problem != null) error = problem else onClose(rule)
            }) { Text(Strings.t(lang, "Lưu", "Save")) }
        },
        dismissButton = { TextButton(onClick = { onClose(null) }) { Text(Strings.t(lang, "Hủy", "Cancel")) } }
    )
}
