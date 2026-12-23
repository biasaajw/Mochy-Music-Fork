// WallpaperRenderer.kt

package com.mochyy.mochymusic.ui.theme

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** the part of the wallpaper picture that is shown, as fractions of its width and height */
internal data class WallpaperCrop(val x: Float, val y: Float, val w: Float, val h: Float)

internal fun wallpaperCropOf(x: Float, y: Float, w: Float, h: Float): WallpaperCrop {
    val width = w.coerceIn(0.05f, 1f)
    val height = h.coerceIn(0.05f, 1f)
    return WallpaperCrop(
        x = x.coerceIn(0f, 1f - width),
        y = y.coerceIn(0f, 1f - height),
        w = width,
        h = height,
    )
}

/** brightness, contrast, saturation and black-and-white folded into one filter; null when nothing is changed */
internal fun wallpaperFilter(
    brightness: Float,
    contrast: Float,
    saturation: Float,
    grayscale: Boolean,
): ColorFilter? {
    val b = brightness.coerceIn(-0.5f, 0.5f) * 255f
    val c = contrast.coerceIn(0.4f, 2f)
    val s = if (grayscale) 0f else saturation.coerceIn(0f, 2f)
    if (b == 0f && c == 1f && s == 1f) return null
    val lr = 0.2126f
    val lg = 0.7152f
    val lb = 0.0722f
    val offset = 128f * (1f - c) + b
    val values = floatArrayOf(
        (lr * (1f - s) + s) * c, lr * 0f + lg * (1f - s) * c, lb * (1f - s) * c, 0f, offset,
        lr * (1f - s) * c, (lg * (1f - s) + s) * c, lb * (1f - s) * c, 0f, offset,
        lr * (1f - s) * c, lg * (1f - s) * c, (lb * (1f - s) + s) * c, 0f, offset,
        0f, 0f, 0f, 1f, 0f,
    )
    return ColorFilter.colorMatrix(ColorMatrix(values))
}

/**
 * The largest crop of the picture that still has [ratio] (width / height), so the visible window is always as wide as
 * the app's own frame and the picture is only ever cropped, never stretched: a picture wider than the frame uses its
 * full height and loses the sides, a taller one uses its full width and loses the top and bottom.
 *
 * [zoom] 1 is the "just covers the frame" crop; above 1 the window gets smaller and can be moved ([centerX], [centerY]
 * are fractions of the picture, 0.5 being the middle) as long as it stays inside the picture.
 */
internal fun coverCrop(
    imageWidth: Int,
    imageHeight: Int,
    ratio: Float,
    zoom: Float = 1f,
    centerX: Float = 0.5f,
    centerY: Float = 0.5f,
): WallpaperCrop {
    if (imageWidth <= 0 || imageHeight <= 0) return wallpaperCropOf(0f, 0f, 1f, 1f)
    val wanted = ratio.takeIf { it > 0.01f } ?: (imageWidth.toFloat() / imageHeight)
    val imageRatio = imageWidth.toFloat() / imageHeight
    val baseW: Float
    val baseH: Float
    if (imageRatio >= wanted) {
        baseH = 1f
        baseW = (wanted / imageRatio).coerceIn(0.05f, 1f)
    } else {
        baseW = 1f
        baseH = (imageRatio / wanted).coerceIn(0.05f, 1f)
    }
    val z = zoom.coerceAtLeast(1f)
    val w = (baseW / z).coerceIn(0.05f, 1f)
    val h = (baseH / z).coerceIn(0.05f, 1f)
    return wallpaperCropOf(centerX - w / 2f, centerY - h / 2f, w, h)
}

/** the zoom a crop of [w] is at, 1 being the cover crop; used to read the saved crop back into the editor */
internal fun zoomOf(coverW: Float, cropW: Float): Float = (coverW / cropW.coerceAtLeast(0.001f)).coerceIn(1f, 3f)

/** draws the picture cropped to [crop] filling [modifier], with the blur and colour filter applied */
@Composable
internal fun WallpaperCanvas(
    image: ImageBitmap,
    crop: WallpaperCrop,
    blur: Float,
    filter: ColorFilter?,
    modifier: Modifier = Modifier,
    rotation: Float = 0f,
    flipH: Boolean = false,
    flipV: Boolean = false,
) {
    val density = LocalDensity.current
    val blurPx = with(density) { blur.coerceIn(0f, 40f).dp.toPx() }
    Canvas(
        modifier = modifier.graphicsLayer {
            if (blurPx > 0.01f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
            }
        },
    ) {
        withTransform({
            // mirrored first, then turned: a picture at 30 degrees is scaled up just enough that its corners still
            // cover the frame, which is what keeps free angles usable instead of showing empty wedges
            if (rotation != 0f || flipH || flipV) {
                scale(
                    scaleX = if (flipH) -1f else 1f,
                    scaleY = if (flipV) -1f else 1f,
                    pivot = center,
                )
                if (rotation != 0f) {
                    rotate(rotation, pivot = center)
                    val radians = Math.toRadians(rotation.toDouble()).toFloat()
                    val cos = kotlin.math.abs(kotlin.math.cos(radians))
                    val sin = kotlin.math.abs(kotlin.math.sin(radians))
                    val box = if (size.height > 0f) size.width / size.height else 1f
                    val needed = cos + sin * maxOf(box, 1f / box.coerceAtLeast(0.01f))
                    scale(needed, needed, pivot = center)
                }
            }
        }) {
            drawWallpaper(image, crop, filter)
        }
    }
}

internal fun DrawScope.drawWallpaper(image: ImageBitmap, crop: WallpaperCrop, filter: ColorFilter?) {
    val iw = image.width.toFloat()
    val ih = image.height.toFloat()
    val sx = (crop.x * iw).roundToInt().coerceIn(0, image.width - 1)
    val sy = (crop.y * ih).roundToInt().coerceIn(0, image.height - 1)
    var sw = (crop.w * iw).roundToInt().coerceIn(1, image.width - sx)
    var sh = (crop.h * ih).roundToInt().coerceIn(1, image.height - sy)
    // the picture is only ever cut, never stretched: a crop saved before the editor kept the app's own ratio (or a bar
    // that is not as tall as the screen) is trimmed around its middle until it matches the box it is drawn into
    val dstW = size.width.roundToInt().coerceAtLeast(1)
    val dstH = size.height.roundToInt().coerceAtLeast(1)
    val sourceRatio = sw.toFloat() / sh
    val boxRatio = dstW.toFloat() / dstH
    if (sourceRatio > boxRatio * 1.002f) {
        val wanted = (sh * boxRatio).roundToInt().coerceIn(1, sw)
        sw = wanted
    } else if (sourceRatio < boxRatio * 0.998f) {
        val wanted = (sw / boxRatio).roundToInt().coerceIn(1, sh)
        sh = wanted
    }
    drawImage(
        image = image,
        srcOffset = IntOffset(sx, sy),
        srcSize = IntSize(sw, sh),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(dstW, dstH),
        filterQuality = FilterQuality.High,
        colorFilter = filter,
    )
}
