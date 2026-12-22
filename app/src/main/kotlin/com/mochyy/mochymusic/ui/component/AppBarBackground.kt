// AppBarBackground.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.runtime.remember
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Size
import com.mochyy.mochymusic.constants.BackgroundColorAKey
import com.mochyy.mochymusic.constants.BackgroundColorBKey
import com.mochyy.mochymusic.constants.BackgroundDirectionKey
import com.mochyy.mochymusic.constants.NavBarStyleKey
import com.mochyy.mochymusic.constants.PaletteDefaults
import com.mochyy.mochymusic.constants.WallpaperVersionKey
import com.mochyy.mochymusic.ui.theme.AppWallpaper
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
 * Ikut Sistem (the phone's own colour), or Setelan Lainnya with Kaca (VitroGlass module), Solid, Gradien, or the
 * wallpaper picture itself. Falls back to the system colour whenever a chosen style has nothing to draw with yet.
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
        "glass" -> FrostedChromeGlass(
            state = glassState,
            pureBlack = pureBlack,
            accentWash = accentWash,
            modifier = modifier,
            surface = surface,
            pill = pill,
            obscured = obscured,
        )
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
            // the page behind already draws the wallpaper; leaving the bar clear lets the same picture continue
            // through the tabs and mini player instead of starting again inside each rounded bar
            Box(modifier.background(Color.Transparent))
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
