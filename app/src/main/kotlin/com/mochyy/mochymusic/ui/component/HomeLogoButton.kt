// HomeLogoButton.kt
package com.mochyy.mochymusic.ui.component

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.SYSTEM_DEFAULT
import com.mochyy.mochymusic.i18n.AppLanguage
import com.mochyy.mochymusic.i18n.activityOrNull
import com.mochyy.mochymusic.i18n.resolveUiLocale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.min

private val MorphColors = listOf(
    Color(0xFF4285F4), // blue
    Color(0xFFEA4335), // red
    Color(0xFFFBBC05), // yellow
    Color(0xFF34A853), // green
)

private fun isIndonesian(locale: Locale): Boolean =
    locale.language == "id" || locale.language == "in"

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
 * Mochy mark in the Home top bar.
 *
 * The colored dots morph into four colored sections of the Mochy outline.
 * The native vector mark then resolves to its normal tint. Tapping still
 * switches the app language between Indonesian and English.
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
    val (code, _) = languageCodeName(resolved.toLanguageTag())
    val scope = rememberCoroutineScope()

    var animationKey by remember { mutableIntStateOf(0) }
    val morphProgress = remember { Animatable(1f) }
    val morphAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(1f) }

    // Repeat the short morph periodically. No continuous animation runs while idle.
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_200)
            animationKey += 1
        }
    }

    LaunchedEffect(animationKey) {
        if (animationKey > 0) {
            morphProgress.snapTo(0f)
            morphAlpha.snapTo(1f)
            logoScale.snapTo(0.96f)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            )
            logoScale.animateTo(1.08f, tween(120))
            logoScale.animateTo(1f, tween(180))
            morphAlpha.animateTo(0f, tween(260))
        }
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = activity != null) {
                animationKey += 1
                val current = runCatching { AppLanguage.selection(context) }
                    .getOrDefault(selection)
                val currentLocale = runCatching {
                    resolveUiLocale(current, AppLanguage.systemLocale(context))
                }.getOrElse { Locale.getDefault() }
                val next = if (isIndonesian(currentLocale)) "en" else "id"
                val (nextCode, nextName) = languageCodeName(next)
                Toast.makeText(context, "$nextCode → $nextName", Toast.LENGTH_SHORT).show()
                if (activity != null) {
                    scope.launch {
                        runCatching { AppLanguage.select(activity, next) }
                            .onFailure {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.app_language_update_failed),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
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
                    alpha = (1f - morphAlpha.value * 0.78f).coerceIn(0.22f, 1f)
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                },
        )

        if (morphAlpha.value > 0.001f) {
            Canvas(Modifier.size(31.dp, 34.dp)) {
                // Coordinates match ic_mochy_mark.xml after its -58/-48 group translation.
                val outline = Path().apply {
                    moveTo(105.5f, 48.3493f)
                    cubicTo(122.167f, 57.972f, 122.167f, 82.028f, 105.5f, 91.651f)
                    lineTo(50f, 123.694f)
                    cubicTo(33.3333f, 133.316f, 12.5f, 121.288f, 12.5f, 102.043f)
                    lineTo(12.5f, 37.9569f)
                    cubicTo(12.5f, 18.7119f, 33.3333f, 6.6838f, 50f, 16.3063f)
                    close()
                }
                val measure = PathMeasure().apply { setPath(outline, false) }
                val scale = min(size.width / 128f, size.height / 139f)
                val left = (size.width - 128f * scale) / 2f
                val top = (size.height - 139f * scale) / 2f
                val revealedLength = measure.length * morphProgress.value

                withTransform({
                    translate(left, top)
                    scale(scale, scale, pivot = Offset.Zero)
                }) {
                    // The four dots start apart, then the four colored outline sections are revealed.
                    val dotRadius = 5.3f * (1f - morphProgress.value).coerceIn(0f, 1f)
                    val dotCenters = listOf(
                        Offset(19f, 19f),
                        Offset(109f, 19f),
                        Offset(109f, 119f),
                        Offset(19f, 119f),
                    )
                    dotCenters.forEachIndexed { index, center ->
                        drawCircle(
                            color = MorphColors[index].copy(alpha = morphAlpha.value),
                            radius = dotRadius,
                            center = center,
                        )
                    }

                    MorphColors.forEachIndexed { index, color ->
                        val start = measure.length * index / MorphColors.size
                        val end = min(
                            measure.length * (index + 1) / MorphColors.size,
                            revealedLength,
                        )
                        if (end > start) {
                            val section = Path()
                            measure.getSegment(start, end, section, startWithMoveTo = true)
                            drawPath(
                                path = section,
                                color = color.copy(alpha = morphAlpha.value),
                                style = Stroke(width = 19f, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
            }
        }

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
