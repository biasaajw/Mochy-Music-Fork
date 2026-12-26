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
                paint.color = colorBackground(config, accent)
                canvas.drawRoundRect(rect, corner, corner, paint)
            }
        }
    }

    private fun drawContent(canvas: Canvas, width: Int, height: Int, config: WidgetLookConfig, cover: Bitmap?) {
        val pad = height * 0.10f

        // the cover art, when the look shows it
        val art = height * 0.62f
        if (config.cover) {
            val artRect = RectF(pad, (height - art) / 2f, pad + art, (height + art) / 2f)
            if (cover != null) {
                canvas.drawBitmap(
                    Bitmap.createScaledBitmap(cover, art.toInt().coerceAtLeast(1), art.toInt().coerceAtLeast(1), true),
                    null, artRect, Paint(Paint.FILTER_BITMAP_FLAG),
                )
            } else {
                val placeholder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
                canvas.drawRoundRect(artRect, art * 0.2f, art * 0.2f, placeholder)
            }
        }

        // the texts, on the card when the look asks for one
        if (config.card) {
            val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
            canvas.drawRoundRect(
                pad, height * 0.14f, width - pad, height * 0.60f,
                height * 0.08f, height * 0.08f, card,
            )
        }
        val textX = if (config.cover) pad + art + width * 0.05f else pad * 1.6f
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        text.textSize = height * 0.13f
        canvas.drawText("Judul Lagu", textX, height * 0.36f, text)
        text.textSize = height * 0.09f
        text.color = 0xB3FFFFFF.toInt()
        canvas.drawText("Nama Artis", textX, height * 0.50f, text)

        // the controls: a capsule behind them when the look asks for one
        val accent = Paint(Paint.ANTI_ALIAS_FLAG)
        accent.color = applyLightness(0xFF7CD4FF.toInt(), config.lightness - 50)
        val cy = height * 0.78f
        if (config.capsule) {
            val capsule = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1FFFFFFF }
            canvas.drawRoundRect(
                width * 0.55f, cy - height * 0.14f, width - pad, cy + height * 0.14f,
                height * 0.14f, height * 0.14f, capsule,
            )
        }
        canvas.drawCircle(width * 0.88f, cy, height * 0.075f, accent)
        accent.alpha = 170
        canvas.drawCircle(width * 0.73f, cy, height * 0.065f, accent)
        canvas.drawCircle(width * 0.62f, cy, height * 0.065f, accent)
    }

    // the cover's middle pixel, good enough for a preview's accent
    private fun accentOfPreview(cover: Bitmap): Int =
        cover.getPixel(cover.width / 2, cover.height / 2) or 0xFF000000.toInt()
}
