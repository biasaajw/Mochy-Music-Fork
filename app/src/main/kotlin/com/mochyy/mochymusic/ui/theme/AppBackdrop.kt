// AppBackdrop.kt

package com.mochyy.mochymusic.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** the picture or gradient drawn behind every screen while the app background is on; the screens on top let it show by having a clear background */
@Composable
internal fun AppBackdrop(mode: String, colorA: Color, colorB: Color, direction: String, dim: Float, wallpaperVersion: Long) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        when (mode) {
            "GRADIENT" -> Box(Modifier.fillMaxSize().background(gradientBrush(colorA, colorB, direction)))
            "WALLPAPER" -> {
                val picture by produceState<ImageBitmap?>(null, wallpaperVersion) {
                    value = withContext(Dispatchers.IO) { AppWallpaper.load(context) }
                    // the brightness is what automatic contrast works from, so it is measured once per picture
                    BackdropRuntime.imageLuminance = withContext(Dispatchers.IO) { AppWallpaper.luminance(context) }
                }
                val image = picture
                if (image != null) {
                    val (cropX) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperCropXKey, defaultValue = 0f,
                    )
                    val (cropY) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperCropYKey, defaultValue = 0f,
                    )
                    val (cropW) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperCropWKey, defaultValue = 1f,
                    )
                    val (cropH) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperCropHKey, defaultValue = 1f,
                    )
                    val (blur) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperBlurKey, defaultValue = 0f,
                    )
                    val (brightness) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperBrightnessKey, defaultValue = 0f,
                    )
                    val (contrast) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperContrastKey, defaultValue = 1f,
                    )
                    val (saturation) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperSaturationKey, defaultValue = 1f,
                    )
                    val (gray) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperGrayKey, defaultValue = false,
                    )
                    val (rotation) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperRotationKey, defaultValue = 0f,
                    )
                    val (flipH) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperFlipHKey, defaultValue = false,
                    )
                    val (flipV) = com.mochyy.mochymusic.utils.rememberPreference(
                        com.mochyy.mochymusic.constants.WallpaperFlipVKey, defaultValue = false,
                    )
                    WallpaperCanvas(
                        image = image,
                        crop = wallpaperCropOf(cropX, cropY, cropW, cropH),
                        blur = blur,
                        filter = wallpaperFilter(brightness, contrast, saturation, gray),
                        modifier = Modifier.fillMaxSize(),
                        rotation = rotation,
                        flipH = flipH,
                        flipV = flipV,
                    )
                } else {
                    // no picture chosen yet: the first color stands in so the screens stay readable
                    Box(Modifier.fillMaxSize().background(colorA))
                }
            }
        }
        if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim.coerceIn(0f, 0.8f))))
    }
}

private fun gradientBrush(a: Color, b: Color, direction: String): Brush = when (direction) {
    "VERTICAL" -> Brush.verticalGradient(listOf(a, b))
    "HORIZONTAL" -> Brush.horizontalGradient(listOf(a, b))
    else -> Brush.linearGradient(listOf(a, b), start = Offset.Zero, end = Offset.Infinite)
}

/** the wallpaper picture, kept as one file in the app's own storage and shrunk to a screen-sized jpeg so it never costs much memory */
internal object AppWallpaper {
    private const val FileName = "appearance_wallpaper.jpg"
    private const val MaxSide = 1920

    private fun file(context: Context) = File(context.filesDir, FileName)

    fun save(context: Context, uri: Uri): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MaxSide) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return false
        file(context).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        true
    }.getOrDefault(false)

    fun load(context: Context): ImageBitmap? {
        val picture = file(context)
        if (!picture.exists()) return null
        return runCatching { BitmapFactory.decodeFile(picture.absolutePath)?.asImageBitmap() }.getOrNull()
    }

    fun delete(context: Context) {
        file(context).delete()
        BackdropRuntime.imageLuminance = 0f
    }

    /** average brightness of the saved picture, sampled on a 24 by 24 grid so it stays cheap */
    fun luminance(context: Context): Float {
        val picture = file(context)
        if (!picture.exists()) return 0f
        return runCatching {
            val bitmap = BitmapFactory.decodeFile(picture.absolutePath) ?: return 0f
            val stepX = (bitmap.width / 24).coerceAtLeast(1)
            val stepY = (bitmap.height / 24).coerceAtLeast(1)
            var sum = 0.0
            var count = 0
            var y = 0
            while (y < bitmap.height) {
                var x = 0
                while (x < bitmap.width) {
                    val c = bitmap.getPixel(x, y)
                    sum += (
                        0.2126 * ((c shr 16) and 0xFF) +
                            0.7152 * ((c shr 8) and 0xFF) +
                            0.0722 * (c and 0xFF)
                        ) / 255.0
                    count++
                    x += stepX
                }
                y += stepY
            }
            bitmap.recycle()
            (sum / count.coerceAtLeast(1)).toFloat()
        }.getOrDefault(0f)
    }
}
