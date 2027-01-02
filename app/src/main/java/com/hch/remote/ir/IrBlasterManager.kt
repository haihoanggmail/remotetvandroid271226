package com.hch.remote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import com.hch.remote.data.DeviceMode

/** Result of an IR transmission attempt. */
sealed class IrResult {
    data class Sent(val brandProfile: String, val keyName: String) : IrResult()
    data object Unavailable : IrResult()
    data class UnsupportedKey(val keyName: String) : IrResult()
    data class Error(val message: String) : IrResult()
}

/** Interface allowing clean JVM unit testing of IR absence / fallback behavior. */
interface IrEmitter {
    val hasIrEmitter: Boolean
    fun transmit(carrierFrequencyHz: Int, patternMicros: IntArray): Boolean
}

/**
 * Built-in ConsumerIrManager wrapper with graceful handling for phones without an IR blaster.
 * Cần quyền TRANSMIT_IR khai báo trong AndroidManifest (quyền thường, không hỏi người dùng); hardware.consumerir required=false.
 */
class AndroidIrEmitter(context: Context) : IrEmitter {
    private val manager: ConsumerIrManager? =
        runCatching { context.applicationContext.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager }
            .getOrNull()

    override val hasIrEmitter: Boolean
        get() = runCatching { manager?.hasIrEmitter() == true }.getOrDefault(false)

    override fun transmit(carrierFrequencyHz: Int, patternMicros: IntArray): Boolean {
        val mgr = manager ?: return false
        if (!hasIrEmitter) return false
        return runCatching {
            mgr.transmit(carrierFrequencyHz, patternMicros)
            true
        }.getOrDefault(false)
    }
}

/**
 * Encodes basic TV remote commands using standard NEC / Samsung / Sony SIRC IR timing patterns
 * so devices with a hardware IR blaster can fall back when Wi-Fi/LAN control temporarily drops.
 */
object IrCodeCatalog {
    data class IrCommand(val freqHz: Int, val pattern: IntArray, val profile: String)

    // Standard NEC 32-bit encoder (38 kHz, 9000us/4500us header, LSB-first)
    fun encodeNec(address: Int, command: Int, profile: String): IrCommand {
        val p = ArrayList<Int>(68)
        p.add(9000); p.add(4500)
        fun writeByte(b: Int) {
            for (bit in 0..7) {
                p.add(560)
                p.add(if (((b shr bit) and 1) == 1) 1690 else 560)
            }
        }
        val addr = address and 0xFF
        val cmd = command and 0xFF
        writeByte(addr)
        writeByte(addr.inv())
        writeByte(cmd)
        writeByte(cmd.inv())
        p.add(560)
        p.add(40000)
        return IrCommand(38_000, p.toIntArray(), profile)
    }

    // Standard Samsung NEC variant (38 kHz, 4500us/4500us header)
    fun encodeSamsung(address: Int, command: Int): IrCommand {
        val p = ArrayList<Int>(68)
        p.add(4500); p.add(4500)
        fun writeByte(b: Int) {
            for (bit in 0..7) {
                p.add(560)
                p.add(if (((b shr bit) and 1) == 1) 1690 else 560)
            }
        }
        val addr = address and 0xFF
        val cmd = command and 0xFF
        writeByte(addr)
        writeByte(addr)
        writeByte(cmd)
        writeByte(cmd.inv())
        p.add(560)
        p.add(40000)
        return IrCommand(38_000, p.toIntArray(), "Samsung-IR")
    }

    // Standard Sony SIRC 12-bit encoder (40 kHz)
    fun encodeSonySirc12(address: Int, command: Int): IrCommand {
        val p = ArrayList<Int>(26)
        p.add(2400); p.add(600)
        for (bit in 0..6) {
            p.add(if (((command shr bit) and 1) == 1) 1200 else 600)
            p.add(600)
        }
        for (bit in 0..4) {
            p.add(if (((address shr bit) and 1) == 1) 1200 else 600)
            p.add(600)
        }
        // Sony yêu cầu lặp khung ít nhất 3 lần, mỗi khung cách nhau ~45 ms (một khung đơn thường bị TV bỏ qua).
        val frame = p.toIntArray()
        frame[frame.size - 1] += maxOf(0, 45_000 - frame.sum())
        return IrCommand(40_000, frame + frame + frame, "Sony-SIRC")
    }

    private val LG_NEC_KEYS = mapOf(
        "POWER" to 0x08, "VOLUME_UP" to 0x02, "VOLUME_DOWN" to 0x03, "VOLUME_MUTE" to 0x09,
        "CHANNEL_UP" to 0x00, "CHANNEL_DOWN" to 0x01, "HOME" to 0x7C, "BACK" to 0x28,
        "DPAD_UP" to 0x40, "DPAD_DOWN" to 0x41, "DPAD_LEFT" to 0x07, "DPAD_RIGHT" to 0x06,
        "DPAD_CENTER" to 0x44, "MENU" to 0x43
    )

    private val SAMSUNG_KEYS = mapOf(
        "POWER" to 0x02, "VOLUME_UP" to 0x07, "VOLUME_DOWN" to 0x0B, "VOLUME_MUTE" to 0x0F,
        "CHANNEL_UP" to 0x12, "CHANNEL_DOWN" to 0x10, "HOME" to 0x79, "BACK" to 0x58,
        "DPAD_UP" to 0x60, "DPAD_DOWN" to 0x61, "DPAD_LEFT" to 0x65, "DPAD_RIGHT" to 0x62,
        "DPAD_CENTER" to 0x68, "MENU" to 0x1A
    )

    private val SONY_SIRC_KEYS = mapOf(
        "POWER" to 0x15, "VOLUME_UP" to 0x12, "VOLUME_DOWN" to 0x13, "VOLUME_MUTE" to 0x14,
        "CHANNEL_UP" to 0x10, "CHANNEL_DOWN" to 0x11, "HOME" to 0x60, "BACK" to 0x62,
        "DPAD_UP" to 0x74, "DPAD_DOWN" to 0x75, "DPAD_LEFT" to 0x34, "DPAD_RIGHT" to 0x33,
        "DPAD_CENTER" to 0x65
    )

    // Standard Toshiba Regza TV NEC codes (address 0x40)
    private val TOSHIBA_NEC_KEYS = mapOf(
        "POWER" to 0x12, "VOLUME_UP" to 0x1A, "VOLUME_DOWN" to 0x1E, "VOLUME_MUTE" to 0x10,
        "CHANNEL_UP" to 0x1B, "CHANNEL_DOWN" to 0x1F, "HOME" to 0x3D, "BACK" to 0x3E,
        "DPAD_UP" to 0x19, "DPAD_DOWN" to 0x1D, "DPAD_LEFT" to 0x42, "DPAD_RIGHT" to 0x40,
        "DPAD_CENTER" to 0x21, "MENU" to 0x5B
    )

    // Common TCL / generic Android TV box NEC fallback codes
    private val GENERIC_NEC_KEYS = mapOf(
        "POWER" to 0x08, "VOLUME_UP" to 0x02, "VOLUME_DOWN" to 0x03, "VOLUME_MUTE" to 0x09,
        "CHANNEL_UP" to 0x00, "CHANNEL_DOWN" to 0x01, "HOME" to 0x12, "BACK" to 0x13,
        "DPAD_UP" to 0x14, "DPAD_DOWN" to 0x15, "DPAD_LEFT" to 0x16, "DPAD_RIGHT" to 0x17,
        "DPAD_CENTER" to 0x18
    )

    /**
     * Chỉ gửi IR cho hãng có bảng mã chuẩn đã công bố (Samsung, LG, Sony). Các hãng khác trả về null:
     * không bắn mã đoán mò, vì mã NEC "chung" có thể điều khiển nhầm TV LG hay thiết bị khác trong phòng.
     */
    fun resolve(mode: DeviceMode, keyName: String): IrCommand? = when (mode) {
        DeviceMode.SAMSUNG, DeviceMode.SAMSUNG_LEGACY -> SAMSUNG_KEYS[keyName]?.let { encodeSamsung(0x07, it) }
        DeviceMode.LG -> LG_NEC_KEYS[keyName]?.let { encodeNec(0x04, it, "LG-NEC") }
        DeviceMode.SONY -> SONY_SIRC_KEYS[keyName]?.let { encodeSonySirc12(0x01, it) }
        else -> null
    }
}

class IrBlasterManager(private val emitter: IrEmitter) {
    constructor(context: Context) : this(AndroidIrEmitter(context))

    val hasIrEmitter: Boolean get() = emitter.hasIrEmitter

    fun sendFallbackKey(mode: DeviceMode, keyName: String): IrResult {
        if (!emitter.hasIrEmitter) return IrResult.Unavailable
        val cmd = IrCodeCatalog.resolve(mode, keyName) ?: return IrResult.UnsupportedKey(keyName)
        return if (emitter.transmit(cmd.freqHz, cmd.pattern)) {
            IrResult.Sent(cmd.profile, keyName)
        } else {
            IrResult.Error("IR transmit failed")
        }
    }
}
