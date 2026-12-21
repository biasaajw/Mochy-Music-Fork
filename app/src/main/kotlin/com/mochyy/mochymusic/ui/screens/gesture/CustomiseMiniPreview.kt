// CustomiseMiniPreview.kt

package com.mochyy.mochymusic.ui.screens.gesture

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Small animated wireframe previews that sit beside a setting (patch 9).
 *
 * Every one is drawn from code (no image files): a few shapes moving or changing with the setting, small enough to
 * sit at the end of a row while still showing at a glance what the setting does — rounded corners rounding, a blur
 * drifting, text lines shimmering, a tab sliding on the nav bar, a wallpaper frame, theme colours cycling.
 */
@Composable
internal fun CustomiseMiniPreview(
    kind: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
) {
    val transition = rememberInfiniteTransition(label = "customiseMiniPreview")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1600, easing = LinearEasing)),
        label = "customiseMiniPreviewPhase",
    )
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val a = tint.copy(alpha = 0.82f)
        val b = tint.copy(alpha = 0.34f)
        val wave = 0.5f + 0.5f * sin(phase * 6.2831855f)
        when (kind) {
            "round" -> {
                val r = w * (0.10f + 0.34f * wave)
                drawRoundRect(color = b, cornerRadius = CornerRadius(r, r), topLeft = Offset.Zero, size = Size(w, h))
            }
            "blur" -> {
                drawCircle(color = b, radius = w * 0.30f, center = Offset(w * 0.30f, h * 0.5f))
                drawCircle(color = a.copy(alpha = 0.55f), radius = w * 0.20f, center = Offset(w * (0.25f + 0.5f * phase), h * 0.5f))
                drawCircle(color = b, radius = w * 0.16f, center = Offset(w * 0.72f, h * 0.5f))
            }
            "text" -> {
                drawLine(b, Offset(0f, h * 0.22f), Offset(w * 0.70f, h * 0.22f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(a, Offset(0f, h * 0.50f), Offset(w * (0.45f + 0.45f * phase), h * 0.50f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(b, Offset(0f, h * 0.78f), Offset(w * 0.60f, h * 0.78f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
            }
            "lyrics" -> {
                drawLine(b, Offset(w * 0.1f, h * 0.25f), Offset(w * 0.75f, h * 0.25f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(a, Offset(w * (0.05f + 0.15f * wave), h * 0.52f), Offset(w * 0.90f, h * 0.52f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                drawLine(b, Offset(w * 0.1f, h * 0.80f), Offset(w * 0.65f, h * 0.80f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
            }
            "nav" -> {
                drawRoundRect(color = b, cornerRadius = CornerRadius(h * 0.25f, h * 0.25f), topLeft = Offset(0f, h * 0.58f), size = Size(w, h * 0.36f))
                drawCircle(color = a, radius = w * 0.11f, center = Offset(w * (0.2f + 0.6f * phase), h * 0.76f))
            }
            "wall" -> {
                val inset = w * 0.08f
                drawRoundRect(color = b, cornerRadius = CornerRadius(inset, inset), topLeft = Offset(inset, inset), size = Size(w - inset * 2f, h - inset * 2f))
                drawCircle(color = a, radius = w * 0.10f, center = Offset(w * 0.32f, h * 0.30f))
                val y = h * (0.50f + 0.28f * phase)
                drawLine(a, Offset(w * 0.16f, y), Offset(w * 0.84f, h * 0.86f), strokeWidth = w * 0.06f)
            }
            "theme" -> {
                val colors = listOf(Color(0xFF8B80F9), Color(0xFF2BC4B0), Color(0xFFF06292), Color(0xFFF2C94C))
                colors.forEachIndexed { i, c ->
                    val on = abs((phase * 4f) - i) < 0.6f
                    drawCircle(
                        color = c.copy(alpha = if (on) 1f else 0.5f),
                        radius = w * (if (on) 0.15f else 0.11f),
                        center = Offset(w * (0.2f + 0.2f * i), h * 0.5f),
                    )
                }
            }
            "animation" -> {
                val cx = w * (0.15f + 0.7f * phase)
                drawLine(b, Offset(w * 0.1f, h * 0.5f), Offset(w * 0.9f, h * 0.5f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawCircle(color = a, radius = w * 0.13f, center = Offset(cx, h * 0.5f))
            }
            else -> {
                drawRoundRect(color = b, cornerRadius = CornerRadius(h * 0.3f, h * 0.3f), topLeft = Offset(w * 0.05f, h * 0.28f), size = Size(w * 0.9f, h * 0.44f))
                drawCircle(color = a, radius = h * 0.16f, center = Offset(w * (0.24f + 0.5f * wave), h * 0.5f))
            }
        }
    }
}

internal fun miniPreviewKindFor(id: String): String = when {
    id.contains("color") || id.contains("palette") || id.contains("accent") || id.contains("theme") || id.contains("dark") || id.contains("pure") -> "theme"
    id.contains("background") || id.contains("wall") || id.contains("panel") || id.contains("dim") -> "wall"
    id.contains("lyric") || id.contains("floating") -> "lyrics"
    id.contains("text") || id.contains("ui") || id.contains("scale") || id.contains("spacing") -> "text"
    id.contains("nav") || id.contains("bar") || id.contains("status") -> "nav"
    id.contains("anim") || id.contains("refresh") || id.contains("motion") || id.contains("speed") -> "animation"
    id.contains("blur") -> "blur"
    id.contains("round") || id.contains("corner") -> "round"
    else -> "toggle"
}
