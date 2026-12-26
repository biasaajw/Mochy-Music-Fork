// WidgetLookRenderer.kt
// F7 — draws the widget look for the settings' live preview. The widget manager applies the
// same maths (WidgetLook.kt) when it builds the real RemoteViews background.

package com.mochyy.mochymusic.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader

class WidgetLookRenderer {

    /** the look as one picture — the settings screen redraws this every time a knob moves */
    fun preview(width: Int, height: Int, config: WidgetLookConfig, cover: Bitmap? = null): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBackground(canvas, width, height, config, cover)
        drawContent(canvas, width, height, config, cover)
        return bitmap
    }

    private fun drawBackground(canvas: Canvas, width: Int, height: Int, config: WidgetLookConfig, cover: Bitmap?) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val corner = height * 0.14f
        val preset = presetColors(config.preset)
        when (config.style) {
            WidgetLookStyle.PLAIN -> {
                // preview assumes night, matching the app's default theme
                paint.color = plainBackground(config.plainBlack, isNightTheme = true)
                canvas.drawRoundRect(rect, corner, corner, paint)
            }
            WidgetLookStyle.GLASS -> {
                if (cover != null) {
                    // shrink hard and scale back up: a cheap frosted glass that reads like the widget's
                    val factor = glassBlurRadius(config.glassClear) * 4
                    val small = Bitmap.createScaledBitmap(
                        cover,
                        (width / factor).coerceAtLeast(1),
                        (height / factor).coerceAtLeast(1),
                        true,
                    )
                    canvas.drawBitmap(small, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                    paint.color = if (config.glassClear) 0x22000000 else 0x66000000
                    canvas.drawRoundRect(rect, corner, corner, paint)
                } else {
                    paint.shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        applyLightness(preset.top.toInt(), config.lightness - 50),
                        applyLightness(preset.bottom.toInt(), config.lightness - 50),
                        Shader.TileMode.CLAMP,
                    )
                    canvas.drawRoundRect(rect, corner, corner, paint)
                }
            }
            WidgetLookStyle.COLOR -> {
                val accent = if (config.useCoverColor) cover?.let { accentOfPreview(it) } else null
                if (accent != null) {
                    paint.color = applyLightness(accent, config.lightness - 50)
                } else {
                    paint.shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        applyLightness(preset.top.toInt(), config.lightness - 50),
                        applyLightness(preset.bottom.toInt(), config.lightness - 50),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(rect, corner, corner, paint)
            }
        }
    }

    // laid out like the home screen widget: texts and lyric left, cover and controls right, progress below
    private fun drawContent(canvas: Canvas, width: Int, height: Int, config: WidgetLookConfig, cover: Bitmap?) {
        val w = width.toFloat()
        val h = height.toFloat()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)

        if (config.card) {
            fill.color = 0x1FFFFFFF
            canvas.drawRoundRect(w * 0.03f, h * 0.45f, w * 0.66f, h * 0.68f, h * 0.05f, h * 0.05f, fill)
        }
        if (config.capsule) {
            fill.color = 0x1FFFFFFF
            canvas.drawRoundRect(w * 0.87f, h * 0.10f, w * 0.97f, h * 0.90f, w * 0.05f, w * 0.05f, fill)
        }

        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        text.textSize = h * 0.065f
        canvas.drawText("Judul Lagu  ·  Nama Artis", w * 0.05f, h * 0.12f, text)
        canvas.drawText("☆", w * 0.71f, h * 0.12f, text)
        text.textSize = h * 0.075f
        canvas.drawText("♪", w * 0.05f, h * 0.53f, text)
        canvas.drawText("Baris lirik yang sedang diputar", w * 0.05f, h * 0.63f, text)

        if (config.cover) {
            val art = h * 0.30f
            val artRect = RectF(w * 0.69f, h * 0.35f, w * 0.69f + art, h * 0.35f + art)
            if (cover != null) {
                canvas.drawBitmap(cover, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                fill.color = 0x33FFFFFF
                canvas.drawRoundRect(artRect, art * 0.12f, art * 0.12f, fill)
            }
        }

        text.textSize = h * 0.08f
        text.textAlign = Paint.Align.CENTER
        canvas.drawText("⏮", w * 0.92f, h * 0.22f, text)
        canvas.drawText("▶", w * 0.92f, h * 0.53f, text)
        canvas.drawText("⏭", w * 0.92f, h * 0.82f, text)

        fill.color = applyLightness(0xFF7CD4FF.toInt(), config.lightness - 50)
        canvas.drawRoundRect(w * 0.05f, h * 0.82f, w * 0.66f, h * 0.835f, h * 0.01f, h * 0.01f, fill)
        text.textAlign = Paint.Align.LEFT
        text.textSize = h * 0.055f
        canvas.drawText("00:00", w * 0.05f, h * 0.90f, text)
        canvas.drawText("03:46", w * 0.58f, h * 0.90f, text)
    }

    // the cover's middle pixel, good enough for a preview's accent
    private fun accentOfPreview(cover: Bitmap): Int =
        cover.getPixel(cover.width / 2, cover.height / 2) or 0xFF000000.toInt()
}
