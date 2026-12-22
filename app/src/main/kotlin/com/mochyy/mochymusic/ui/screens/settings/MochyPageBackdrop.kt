// MochyPageBackdrop.kt

package com.mochyy.mochymusic.ui.screens.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.mochyy.mochymusic.constants.BackgroundModeKey
import com.mochyy.mochymusic.constants.WallpaperBlurKey
import com.mochyy.mochymusic.constants.WallpaperBrightnessKey
import com.mochyy.mochymusic.constants.WallpaperContrastKey
import com.mochyy.mochymusic.constants.WallpaperCropHKey
import com.mochyy.mochymusic.constants.WallpaperCropWKey
import com.mochyy.mochymusic.constants.WallpaperCropXKey
import com.mochyy.mochymusic.constants.WallpaperCropYKey
import com.mochyy.mochymusic.constants.WallpaperGrayKey
import com.mochyy.mochymusic.constants.WallpaperSaturationKey
import com.mochyy.mochymusic.constants.WallpaperVersionKey
import com.mochyy.mochymusic.ui.theme.AppPage
import com.mochyy.mochymusic.ui.theme.AppWallpaper
import com.mochyy.mochymusic.ui.theme.BackdropRuntime
import com.mochyy.mochymusic.ui.theme.WallpaperCanvas
import com.mochyy.mochymusic.ui.theme.wallpaperCropOf
import com.mochyy.mochymusic.ui.theme.wallpaperFilter
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The Mochy page background: the wallpaper a little blurred with a soft fade and settle on entry, or the gradient
 * with just the fade. When the page is left out of "Tampilkan wallpaper di" it stays black.
 */
@Composable
internal fun MochyPageBackdrop(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val (mode) = rememberPreference(BackgroundModeKey, defaultValue = "NONE")
    val (version) = rememberPreference(WallpaperVersionKey, defaultValue = 0L)
    val (cropX) = rememberPreference(WallpaperCropXKey, defaultValue = 0f)
    val (cropY) = rememberPreference(WallpaperCropYKey, defaultValue = 0f)
    val (cropW) = rememberPreference(WallpaperCropWKey, defaultValue = 1f)
    val (cropH) = rememberPreference(WallpaperCropHKey, defaultValue = 1f)
    val (blur) = rememberPreference(WallpaperBlurKey, defaultValue = 0f)
    val (brightness) = rememberPreference(WallpaperBrightnessKey, defaultValue = 0f)
    val (contrast) = rememberPreference(WallpaperContrastKey, defaultValue = 1f)
    val (saturation) = rememberPreference(WallpaperSaturationKey, defaultValue = 1f)
    val (gray) = rememberPreference(WallpaperGrayKey, defaultValue = false)

    val visible = BackdropRuntime.pageVisible(AppPage.SETTINGS)
    val fade = remember { Animatable(0f) }
    LaunchedEffect(mode, visible) {
        fade.snapTo(0f)
        fade.animateTo(1f, tween(460))
    }

    if (!visible || mode == "NONE") {
        Box(modifier.background(Color.Black))
        return
    }

    if (mode == "WALLPAPER") {
        val picture by produceState<ImageBitmap?>(null, version) {
            value = withContext(Dispatchers.IO) { AppWallpaper.load(context) }
        }
        val image = picture
        if (image != null) {
            WallpaperCanvas(
                image = image,
                crop = wallpaperCropOf(cropX, cropY, cropW, cropH),
                // a little blur behind the Mochy page, plus the user's own wallpaper blur
                blur = (blur + 14f).coerceAtMost(40f),
                filter = wallpaperFilter(brightness, contrast, saturation, gray),
                modifier = modifier.graphicsLayer {
                    alpha = fade.value
                    val s = 1.03f - 0.03f * fade.value
                    scaleX = s
                    scaleY = s
                },
            )
        } else {
            Box(modifier.graphicsLayer { alpha = fade.value }.background(BackdropRuntime.pageFill(Color.Black, AppPage.SETTINGS)))
        }
    } else {
        Box(
            modifier
                .graphicsLayer { alpha = fade.value }
                .background(BackdropRuntime.pageFill(Color.Black, AppPage.SETTINGS)),
        )
    }
}
