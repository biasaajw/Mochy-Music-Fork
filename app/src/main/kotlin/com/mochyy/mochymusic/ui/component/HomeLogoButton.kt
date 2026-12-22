// HomeLogoButton.kt

package com.mochyy.mochymusic.ui.component

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.SYSTEM_DEFAULT
import com.mochyy.mochymusic.i18n.AppLanguage
import com.mochyy.mochymusic.i18n.activityOrNull
import com.mochyy.mochymusic.i18n.resolveUiLocale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val GoogleDots = listOf(
    Color(0xFF4285F4), // blue
    Color(0xFFEA4335), // red
    Color(0xFFFBBC05), // yellow
    Color(0xFF34A853), // green
)

private fun isIndonesian(locale: Locale): Boolean = locale.language == "id" || locale.language == "in"

private fun languageCodeName(tag: String): Pair<String, String> {
    val locale = Locale.forLanguageTag(tag)
    val language = locale.language.lowercase(Locale.ROOT)
    val code = when (language) {
        "in", "id" -> "ID"
        "en" -> "EN"
        else -> language.uppercase(Locale.ROOT).ifBlank { tag.uppercase(Locale.ROOT) }
    }
    val name = when (language) {
        "in", "id" -> "Indonesia"
        "en" -> "English"
        else -> locale.getDisplayName(locale)
    }
    return code to name
}

/**
 * The Mochy mark in the Home top bar. A tap plays a short Google-style dot animation that gathers into the mark,
 * then switches the app language between Indonesia and English. The full language picker in Settings is untouched.
 */
@Composable
fun HomeLogoButton(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.activityOrNull() }
    val selection = remember(context) {
        runCatching { AppLanguage.selection(context) }.getOrDefault(SYSTEM_DEFAULT)
    }
    val resolved = remember(selection) {
        runCatching {
            resolveUiLocale(selection, AppLanguage.systemLocale(context))
        }.getOrElse { Locale.getDefault() }
    }
    val (code, name) = languageCodeName(resolved.toLanguageTag())
    val scope = rememberCoroutineScope()

    var taps by remember { mutableIntStateOf(0) }
    val gather = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }

    // plays by itself every few seconds, and again on every tap; the dots are only drawn during the short flight
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_200)
            taps += 1
        }
    }

    LaunchedEffect(taps) {
        if (taps > 0) {
            gather.snapTo(0f)
            gather.animateTo(1f, tween(620))
            scale.snapTo(1f)
            scale.animateTo(1.14f, tween(140))
            scale.animateTo(1f, tween(220))
        }
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = activity != null) {
                taps += 1
                val current = runCatching { AppLanguage.selection(context) }.getOrDefault(selection)
                val currentLocale = runCatching { resolveUiLocale(current, AppLanguage.systemLocale(context)) }
                    .getOrElse { Locale.getDefault() }
                val next = if (isIndonesian(currentLocale)) "en" else "id"
                val (nextCode, nextName) = languageCodeName(next)
                Toast.makeText(context, "$nextCode → $nextName", Toast.LENGTH_SHORT).show()
                if (activity != null) {
                    scope.launch {
                        runCatching { AppLanguage.select(activity, next) }
                            .onFailure { Toast.makeText(context, context.getString(R.string.app_language_update_failed), Toast.LENGTH_SHORT).show() }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mochy_mark),
            contentDescription = stringResource(R.string.app_name),
            tint = tint,
            modifier = Modifier
                .size(31.dp, 34.dp)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                },
        )
        // the coloured dots gathering into the mark: only drawn while the tap animation runs, so idle costs nothing
        if (taps > 0 && gather.value < 1f) {
            val t = gather.value
            Canvas(Modifier.matchParentSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val spread = size.minDimension * 0.62f
                val r = size.minDimension * 0.085f * (1f - t * 0.4f)
                GoogleDots.forEachIndexed { index, color ->
                    val angle = (index * 90f + 20f) * (Math.PI / 180f).toFloat()
                    val startX = cx + kotlin.math.cos(angle) * spread
                    val startY = cy + kotlin.math.sin(angle) * spread
                    val x = startX + (cx - startX) * t
                    val y = startY + (cy - startY) * t
                    drawCircle(color = color.copy(alpha = (1f - t * 0.85f).coerceIn(0f, 1f)), radius = r, center = Offset(x, y), style = Fill)
                }
            }
        }
        // the active language code, small in the corner, so the current language is always visible
        Text(
            text = code,
            color = tint.copy(alpha = 0.9f),
            fontSize = 8.sp,
            letterSpacing = 0.04.em,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 1.dp)
                .clip(RoundedCornerShape(5.dp))
                .padding(horizontal = 2.dp),
        )
    }
}
