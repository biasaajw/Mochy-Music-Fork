// AppBarBackground.kt

package com.mochyy.mochymusic.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.mochyy.mochymusic.constants.BackgroundColorAKey
import com.mochyy.mochymusic.constants.BackgroundColorBKey
import com.mochyy.mochymusic.constants.BackgroundDirectionKey
import com.mochyy.mochymusic.constants.NavBarStyleKey
import com.mochyy.mochymusic.constants.PaletteDefaults
import com.mochyy.mochymusic.constants.WallpaperBarRuleKey
import com.mochyy.mochymusic.constants.WallpaperBarSampleBottomKey
import com.mochyy.mochymusic.constants.WallpaperBarSampleMiniKey
import com.mochyy.mochymusic.constants.WallpaperBarSampleTopKey
import com.mochyy.mochymusic.constants.WallpaperBlurKey
import com.mochyy.mochymusic.constants.WallpaperFlipHKey
import com.mochyy.mochymusic.constants.WallpaperFlipVKey
import com.mochyy.mochymusic.constants.WallpaperRotationKey
import com.mochyy.mochymusic.constants.WallpaperBrightnessKey
import com.mochyy.mochymusic.constants.WallpaperContrastKey
import com.mochyy.mochymusic.constants.WallpaperCropHKey
import com.mochyy.mochymusic.constants.WallpaperCropWKey
import com.mochyy.mochymusic.constants.WallpaperCropXKey
import com.mochyy.mochymusic.constants.WallpaperCropYKey
import com.mochyy.mochymusic.constants.WallpaperGrayKey
import com.mochyy.mochymusic.constants.WallpaperSaturationKey
import com.mochyy.mochymusic.constants.WallpaperVersionKey
import com.mochyy.mochymusic.ui.theme.AppWallpaper
import com.mochyy.mochymusic.ui.theme.WallpaperCanvas
import com.mochyy.mochymusic.ui.theme.wallpaperCropOf
import com.mochyy.mochymusic.ui.theme.wallpaperFilter
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** the top-level styles of the bottom bar: follow the phone's colour system, or one of the custom styles */
@Composable
internal fun barStyleOf(raw: String): String = when (raw) {
    "glass", "solid", "gradient", "backdrop" -> raw
    else -> "system"
}

/**
 * The background of the bottom bar and the mini player above it, following the Gaya bilah bawah setting:
 * Ikut Sistem (the phone's own colour), or Setelan Lainnya with Kaca (Mochy's own frosted glass), Solid, Gradien, or
 * the wallpaper picture itself. Falls back to the system colour whenever a chosen style has nothing to draw with yet.
 */
@Composable
fun AppBarBackground(
    glassState: GlassState,
    pureBlack: Boolean,
    accentWash: (() -> Color)?,
    modifier: Modifier = Modifier,
    surface: ChromeSurface = ChromeSurface.NavBar,
    pill: ((Size) -> ChromePill?)? = null,
    obscured: (() -> Boolean)? = null,
) {
    val context = LocalContext.current
    val (rawStyle) = rememberPreference(NavBarStyleKey, defaultValue = "system")
    val style = when (rawStyle) {
        "glass", "solid", "gradient", "backdrop" -> rawStyle
        else -> "system"
    }
    when (style) {
        "glass" -> {
            // Mochy's own frosted glass: a real blur of what is behind the bar plus a lit edge. No module and no shader
            // is used here, so a phone whose driver refuses a runtime shader still gets a glass bar.
            GlassGuard.rendering(context)
            Box(modifier) {
                FrostedChromeGlass(
                    state = glassState,
                    pureBlack = pureBlack,
                    accentWash = accentWash,
                    modifier = Modifier.fillMaxSize(),
                    surface = surface,
                    pill = pill,
                    obscured = obscured,
                    allowModuleGlass = false,
                )
                // the lit edge the liquid glass had: a soft sheen falling from the top, painted with a plain gradient
                // so nothing here can fail on a driver
                Box(
                    modifier = Modifier.fillMaxSize().drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.10f),
                                1f to Color.Transparent,
                                startY = 0f,
                                endY = size.height * 0.55f,
                            ),
                        )
                    },
                )
            }
        }
        "solid" -> {
            // the advanced panel colour: the palette's panel colour even while the theme keeps surfaces clear over a picture
            val panel = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f)
            Box(modifier.background(if (pureBlack) Color.Black else panel))
        }
        "gradient" -> {
            val (a) = rememberPreference(BackgroundColorAKey, defaultValue = PaletteDefaults.gradientA)
            val (b) = rememberPreference(BackgroundColorBKey, defaultValue = PaletteDefaults.gradientB)
            val (dir) = rememberPreference(BackgroundDirectionKey, defaultValue = "DIAGONAL")
            val brush = remember(a, b, dir) {
                when (dir) {
                    "VERTICAL" -> Brush.verticalGradient(listOf(Color(a), Color(b)))
                    "HORIZONTAL" -> Brush.horizontalGradient(listOf(Color(a), Color(b)))
                    else -> Brush.linearGradient(listOf(Color(a), Color(b)), start = Offset.Zero, end = Offset.Infinite)
                }
            }
            Box(modifier.drawBehind { drawRect(brush = brush) })
        }
        "backdrop" -> {
            // the wallpaper style: the same picture, framing and filter as the page behind, drawn in the bar's own shape
            // with a little more blur and a light tint so the tabs stay readable over a busy picture
            WallpaperChrome(pureBlack, modifier, surface)
        }
        else -> {
            // Ikut Sistem: the phone's own Material You colour where android has it, the app's surface otherwise
            val dynamicSurface = remember(context) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { dynamicDarkColorScheme(context).surfaceContainer }.getOrNull()
                } else null
            }
            Box(modifier.background(if (pureBlack) Color.Black else dynamicSurface ?: MaterialTheme.colorScheme.surfaceContainer))
        }
    }
}

/**
 * The wallpaper itself as the bar's own surface: the picture, the crop and the colour filter the pages use, blurred a
 * little more than the page and laid under a light tint. It is the Patch 10 look, kept readable on a busy picture.
 */
@Composable
private fun WallpaperChrome(pureBlack: Boolean, modifier: Modifier, surface: ChromeSurface) {
    val context = LocalContext.current
    val (version) = rememberPreference(WallpaperVersionKey, defaultValue = 0L)
    val (cropX) = rememberPreference(WallpaperCropXKey, defaultValue = 0f)
    val (cropY) = rememberPreference(WallpaperCropYKey, defaultValue = 0f)
    val (cropW) = rememberPreference(WallpaperCropWKey, defaultValue = 1f)
    val (cropH) = rememberPreference(WallpaperCropHKey, defaultValue = 1f)
    val (pageBlur) = rememberPreference(WallpaperBlurKey, defaultValue = 0f)
    val (brightness) = rememberPreference(WallpaperBrightnessKey, defaultValue = 0f)
    val (contrast) = rememberPreference(WallpaperContrastKey, defaultValue = 1f)
    val (saturation) = rememberPreference(WallpaperSaturationKey, defaultValue = 1f)
    val (gray) = rememberPreference(WallpaperGrayKey, defaultValue = false)
    val (rotation) = rememberPreference(WallpaperRotationKey, defaultValue = 0f)
    // Patch 12: this bar can be pointed at its own part of the picture, independent of the page and of the other bar
    val (barRule) = rememberPreference(WallpaperBarRuleKey, defaultValue = "coordinated")
    val sampleKey = when (surface) {
        ChromeSurface.MiniPlayer -> WallpaperBarSampleMiniKey
        ChromeSurface.WideBar -> WallpaperBarSampleTopKey
        else -> WallpaperBarSampleBottomKey
    }
    val (barSample) = rememberPreference(sampleKey, defaultValue = "0.5,0.5,1")
    val barCrop = remember(barRule, barSample) {
        if (barRule != "custom") null else {
            val parts = barSample.split(',').mapNotNull { it.trim().toFloatOrNull() }
            val cx = parts.getOrNull(0) ?: 0.5f
            val cy = parts.getOrNull(1) ?: 0.5f
            val zoom = (parts.getOrNull(2) ?: 1f).coerceIn(1f, 2f)
            val w = (1f / zoom).coerceIn(0.05f, 1f)
            val h = (1f / zoom).coerceIn(0.05f, 1f)
            wallpaperCropOf((cx - w / 2f).coerceIn(0f, 1f - w), (cy - h / 2f).coerceIn(0f, 1f - h), w, h)
        }
    }
    val (flipH) = rememberPreference(WallpaperFlipHKey, defaultValue = false)
    val (flipV) = rememberPreference(WallpaperFlipVKey, defaultValue = false)
    val picture by produceState<ImageBitmap?>(null, version) {
        value = withContext(Dispatchers.IO) { AppWallpaper.load(context) }
    }
    val image = picture
    if (image == null) {
        // nothing chosen yet: the panel colour stands in, as the solid style does
        Box(modifier.background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh))
        return
    }
    Box(modifier) {
        WallpaperCanvas(
            image = image,
            crop = barCrop ?: wallpaperCropOf(cropX, cropY, cropW, cropH),
            // a touch more blur than the page so text and icons sit on a softer picture
            blur = (pageBlur + BarExtraBlur).coerceAtMost(40f),
            filter = wallpaperFilter(brightness, contrast, saturation, gray),
            modifier = Modifier.fillMaxSize(),
            rotation = rotation,
            flipH = flipH,
            flipV = flipV,
        )
        // a light tint, so a bright picture under the tabs does not wash the icons out
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = BarTintAlpha)))
    }
}

/** how much blur the bar adds on top of the page's own blur, in dp */
private const val BarExtraBlur = 9f

/** how much black the bar lays over the picture, 0-1 */
private const val BarTintAlpha = 0.16f
