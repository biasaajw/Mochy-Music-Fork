// WallpaperBarsCard.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.WallpaperBarRuleKey
import com.mochyy.mochymusic.constants.WallpaperBarSampleBottomKey
import com.mochyy.mochymusic.constants.WallpaperBarSampleMiniKey
import com.mochyy.mochymusic.constants.WallpaperBarSampleTopKey
import com.mochyy.mochymusic.utils.rememberPreference
import kotlin.math.roundToInt

/**
 * Patch 12: which part of the wallpaper each bar shows.
 *
 * **Terkoordinasi** (bawaan) keeps every bar on the part of the picture that is behind it, so the bar looks like a
 * window cut out of the page. **Kustom** lets each bar be pointed at any of nine areas of the picture, with its own
 * zoom, for people who want the bottom bar on a different part of the photo from the mini player.
 */
@Composable
internal fun WallpaperBarsCard(barStyle: String = "backdrop") {
    val (rule, setRule) = rememberPreference(WallpaperBarRuleKey, defaultValue = "coordinated")
    val (bottom, setBottom) = rememberPreference(WallpaperBarSampleBottomKey, defaultValue = "0.5,0.5,1")
    val (mini, setMini) = rememberPreference(WallpaperBarSampleMiniKey, defaultValue = "0.5,0.5,1")
    val (top, setTop) = rememberPreference(WallpaperBarSampleTopKey, defaultValue = "0.5,0.5,1")

    StudioCard(
        title = stringResource(R.string.p12_wallpaper_bars_title),
        description = stringResource(R.string.p12_wallpaper_bars_rule),
        scope = "Patch 12",
    ) {
        // Patch 13: only the Wallpaper bar style draws the picture itself, so on the other styles this card would move
        // nothing; saying it here is better than leaving a control that looks broken
        if (barStyle != "backdrop") {
            Text(
                stringResource(R.string.p13_bars_need_wallpaper_style),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        StudioSegmented(
            options = listOf(
                "coordinated" to stringResource(R.string.p12_wallpaper_bars_coordinated),
                "custom" to stringResource(R.string.p12_wallpaper_bars_custom),
            ),
            selected = rule,
            onSelect = setRule,
        )
        if (rule == "custom") {
            BarSample(
                label = stringResource(R.string.p12_wallpaper_bars_bottom),
                value = bottom,
                onChange = setBottom,
            )
            BarSample(
                label = stringResource(R.string.p12_wallpaper_bars_mini),
                value = mini,
                onChange = setMini,
            )
            BarSample(
                label = stringResource(R.string.p12_wallpaper_bars_top),
                value = top,
                onChange = setTop,
            )
        }
    }
}

/** one bar: a 3×3 map of the picture to tap, and how far in to zoom */
@Composable
private fun BarSample(label: String, value: String, onChange: (String) -> Unit) {
    val parts = value.split(',').mapNotNull { it.trim().toFloatOrNull() }
    val centerX = parts.getOrNull(0) ?: 0.5f
    val centerY = parts.getOrNull(1) ?: 0.5f
    val zoom = parts.getOrNull(2) ?: 1f

    fun emit(x: Float, y: Float, z: Float) {
        onChange("%.3f,%.3f,%.3f".format(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f), z.coerceIn(1f, 2f)))
    }

    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${zoom.roundToInt()}×",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (row in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (col in 0..2) {
                            val cx = 0.2f + col * 0.3f
                            val cy = 0.2f + row * 0.3f
                            val selected = kotlin.math.abs(cx - centerX) < 0.16f && kotlin.math.abs(cy - centerY) < 0.16f
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    )
                                    .clickable { emit(cx, cy, zoom) },
                            )
                        }
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.p12_wallpaper_bars_zoom),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = zoom,
                    onValueChange = { emit(centerX, centerY, it) },
                    valueRange = 1f..2f,
                )
            }
        }
    }
}
