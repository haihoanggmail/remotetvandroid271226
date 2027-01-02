package com.hch.remote.lock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import java.io.ByteArrayOutputStream

/** Vẽ ảnh thông báo "TV đang bị khóa" (1920x1080) để chiếu lên TV: ổ khóa lớn, tiêu đề, lời nhắn, giờ mở lại. */
object LockImage {
    const val W = 1920
    const val H = 1080

    fun render(message: String, resumeAt: String): ByteArray {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), message, resumeAt)
        val out = ByteArrayOutputStream(256 * 1024)
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bmp.recycle()
        return out.toByteArray()
    }

    fun draw(c: Canvas, message: String, resumeAt: String) {
        val w = W.toFloat()
        val h = H.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Nền xanh đêm
        p.shader = LinearGradient(0f, 0f, 0f, h, 0xFF0B1B3A.toInt(), 0xFF1B3F73.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        p.shader = null

        // Sao
        p.color = Color.argb(200, 255, 255, 255)
        val stars = listOf(
            floatArrayOf(180f, 150f, 5f), floatArrayOf(420f, 90f, 4f), floatArrayOf(300f, 330f, 3f),
            floatArrayOf(620f, 200f, 4f), floatArrayOf(1350f, 120f, 5f), floatArrayOf(1500f, 330f, 3f),
            floatArrayOf(1760f, 420f, 4f), floatArrayOf(240f, 560f, 3f), floatArrayOf(1650f, 600f, 4f)
        )
        stars.forEach { c.drawCircle(it[0], it[1], it[2], p) }

        // Trăng lưỡi liềm
        val moon = Path().apply { addCircle(1640f, 190f, 84f, Path.Direction.CW) }
        val bite = Path().apply { addCircle(1688f, 160f, 74f, Path.Direction.CW) }
        moon.op(bite, Path.Op.DIFFERENCE)
        p.color = 0xFFFFE9A8.toInt()
        c.drawPath(moon, p)

        // Ổ khóa
        val cy = 300f
        p.color = Color.argb(40, 255, 255, 255)
        c.drawCircle(960f, cy + 20f, 190f, p)

        val shackle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 36f
            strokeCap = Paint.Cap.ROUND
            color = 0xFFE6E9F0.toInt()
        }
        val path = Path().apply {
            moveTo(908f, cy - 10f)
            lineTo(908f, cy - 60f)
            arcTo(RectF(908f, cy - 112f, 1012f, cy - 8f), 180f, 180f)
            lineTo(1012f, cy - 10f)
        }
        c.drawPath(path, shackle)

        p.color = 0xFFFFC83D.toInt()
        c.drawRoundRect(RectF(850f, cy - 10f, 1070f, cy + 140f), 28f, 28f, p)
        p.color = 0xFF0B1B3A.toInt()
        c.drawCircle(960f, cy + 50f, 22f, p)
        c.drawRoundRect(RectF(950f, cy + 55f, 970f, cy + 105f), 8f, 8f, p)

        // Tiêu đề
        val title = "TV ĐANG BỊ KHÓA"
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = 112f
        }
        while (tp.measureText(title) > w * 0.88f && tp.textSize > 40f) tp.textSize -= 4f
        c.drawText(title, w / 2f, 600f, tp)

        // Lời nhắn (tối đa 3 dòng)
        val text = message.ifBlank { "Đã đến giờ nghỉ ngơi. Hãy tắt TV nhé!" }
        val mp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD7E3FF.toInt()
            typeface = Typeface.DEFAULT
            textSize = 56f
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, mp, 1500)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        c.save()
        c.translate((w - 1500f) / 2f, 650f)
        layout.draw(c)
        c.restore()

        // Giờ mở lại
        val chipText = "Mở lại lúc $resumeAt"
        val cp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF08331F.toInt()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = 60f
        }
        val tw = cp.measureText(chipText)
        p.color = 0xFF2EC27E.toInt()
        c.drawRoundRect(RectF(w / 2f - tw / 2f - 52f, 905f, w / 2f + tw / 2f + 52f, 1005f), 50f, 50f, p)
        c.drawText(chipText, w / 2f, 905f + 68f, cp)
    }
}
