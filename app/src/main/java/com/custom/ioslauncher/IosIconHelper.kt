package com.custom.ioslauncher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IosIconHelper {

    fun buildIconForApp(packageName: String, label: String, original: Drawable, sizePx: Int = 192): Bitmap {
        val pkg = packageName.lowercase()
        val lbl = label.lowercase()

        return when {
            pkg.contains("calendar") || lbl == "calendar" || lbl == "calendrier" -> drawCalendarIcon(sizePx)
            pkg.contains("dialer") || pkg.contains("telecom") || lbl == "phone" || lbl == "téléphone" ->
                drawGradientSymbolIcon(sizePx, "#5BF573", "#27C941", "📞")
            pkg.contains("mms") || pkg.contains("messaging") || lbl == "messages" ->
                drawGradientSymbolIcon(sizePx, "#5BF573", "#27C941", "💬")
            pkg.contains("chrome") || pkg.contains("browser") || lbl.contains("browser") || lbl.contains("navigateur") ->
                drawGradientSymbolIcon(sizePx, "#32A8FF", "#0066FF", "🧭")
            pkg.contains("music") || pkg.contains("audio") || lbl == "music" || lbl == "musique" ->
                drawGradientSymbolIcon(sizePx, "#FA5C7C", "#FC2B48", "🎵")
            pkg.contains("camera") || lbl == "camera" || lbl == "appareil photo" ->
                drawGradientSymbolIcon(sizePx, "#D1D5DB", "#9CA3AF", "📷")
            pkg.contains("settings") || lbl == "settings" || lbl == "paramètres" ->
                drawGradientSymbolIcon(sizePx, "#9CA3AF", "#6B7280", "⚙️")
            pkg.contains("clock") || pkg.contains("deskclock") || lbl == "clock" || lbl == "horloge" ->
                drawGradientSymbolIcon(sizePx, "#1F2937", "#111827", "🕒")
            pkg.contains("notes") || pkg.contains("memo") || lbl == "notes" ->
                drawNotesIcon(sizePx)
            else -> toIosSquircle(original, sizePx)
        }
    }

    private fun drawCalendarIcon(sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = sizePx * 0.225f
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(path)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRect(rect, bg)

        val now = Date()
        val dayStr = SimpleDateFormat("EEE", Locale.ENGLISH).format(now)
        val numStr = SimpleDateFormat("d", Locale.ENGLISH).format(now)

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF3B30")
            textSize = sizePx * 0.20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(dayStr, sizePx / 2f, sizePx * 0.34f, dayPaint)

        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = sizePx * 0.48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(numStr, sizePx / 2f, sizePx * 0.80f, numPaint)
        return output
    }

    private fun drawNotesIcon(sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = sizePx * 0.225f
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(path)

        canvas.drawColor(Color.WHITE)
        val header = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FACC15") }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx * 0.28f, header)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 3f
        }
        canvas.drawLine(0f, sizePx * 0.48f, sizePx.toFloat(), sizePx * 0.48f, linePaint)
        canvas.drawLine(0f, sizePx * 0.68f, sizePx.toFloat(), sizePx * 0.68f, linePaint)
        return output
    }

    private fun drawGradientSymbolIcon(sizePx: Int, topColor: String, bottomColor: String, symbol: String): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = sizePx * 0.225f
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(path)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, sizePx.toFloat(),
                Color.parseColor(topColor),
                Color.parseColor(bottomColor),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bgPaint)

        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.50f
            textAlign = Paint.Align.CENTER
        }
        val yPos = (sizePx / 2f) - ((txtPaint.descent() + txtPaint.ascent()) / 2f)
        canvas.drawText(symbol, sizePx / 2f, yPos, txtPaint)
        return output
    }

    fun toIosSquircle(drawable: Drawable, sizePx: Int = 192): Bitmap {
        val rawBitmap = drawableToBitmap(drawable, sizePx)
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = sizePx * 0.225f
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        canvas.clipPath(path)
        canvas.drawColor(Color.WHITE)

        val inset = (sizePx * 0.05f).toInt()
        val destRect = RectF(inset.toFloat(), inset.toFloat(), (sizePx - inset).toFloat(), (sizePx - inset).toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(rawBitmap, null, destRect, paint)
        return output
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }
}
