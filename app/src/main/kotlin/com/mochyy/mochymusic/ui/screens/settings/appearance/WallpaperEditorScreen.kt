// WallpaperEditorScreen.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.WallpaperBlurKey
import com.mochyy.mochymusic.constants.WallpaperBrightnessKey
import com.mochyy.mochymusic.constants.WallpaperContrastKey
import com.mochyy.mochymusic.constants.WallpaperCropHKey
import com.mochyy.mochymusic.constants.WallpaperCropWKey
import com.mochyy.mochymusic.constants.WallpaperCropXKey
import com.mochyy.mochymusic.constants.WallpaperCropYKey
import com.mochyy.mochymusic.constants.WallpaperFlipHKey
import com.mochyy.mochymusic.constants.WallpaperFlipVKey
import com.mochyy.mochymusic.constants.WallpaperGrayKey
import com.mochyy.mochymusic.constants.WallpaperRotationKey
import com.mochyy.mochymusic.constants.WallpaperSaturationKey
import com.mochyy.mochymusic.ui.theme.AppWallpaper
import com.mochyy.mochymusic.ui.theme.WallpaperCanvas
import com.mochyy.mochymusic.ui.theme.coverCrop
import com.mochyy.mochymusic.ui.theme.wallpaperFilter
import com.mochyy.mochymusic.ui.theme.zoomOf
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

const val WallpaperEditorRoute = "wallpaper_editor"

/** the zoom the editor offers: 1 is the picture just covering the app's frame, 3 is a third of the picture across */
private const val MinZoom = 1f
private const val MaxZoom = 3f

/**
 * The wallpaper editor. The picture is always framed the way the app draws it: the window's own width-to-height ratio
 * decides how much of the picture is used, so it can only be cropped around its middle, never squashed. Pinch zooms
 * (1x to 3x) and a drag moves the window, but only along a side where there is picture left over; a picture that
 * already has the window's ratio is shown whole and cannot be moved at all.
 */
@Composable
fun WallpaperEditorScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    // the window's own ratio, read from the screen this editor fills; the configuration is only the first frame's guess
    val configRatio = configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.coerceAtLeast(1).toFloat()
    var windowRatio by remember { mutableFloatStateOf(0f) }
    val ratio = if (windowRatio > 0.01f) windowRatio else configRatio

    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(Unit) {
        image = withContext(Dispatchers.IO) { AppWallpaper.load(context) }
    }

    val (savedCropX) = rememberPreference(WallpaperCropXKey, defaultValue = 0f)
    val (savedCropY) = rememberPreference(WallpaperCropYKey, defaultValue = 0f)
    val (savedCropW) = rememberPreference(WallpaperCropWKey, defaultValue = 1f)
    val (savedCropH) = rememberPreference(WallpaperCropHKey, defaultValue = 1f)
    val (savedBlur) = rememberPreference(WallpaperBlurKey, defaultValue = 0f)
    val (savedBrightness) = rememberPreference(WallpaperBrightnessKey, defaultValue = 0f)
    val (savedContrast) = rememberPreference(WallpaperContrastKey, defaultValue = 1f)
    val (savedSaturation) = rememberPreference(WallpaperSaturationKey, defaultValue = 1f)
    val (savedGray) = rememberPreference(WallpaperGrayKey, defaultValue = false)
    val (savedRotation) = rememberPreference(WallpaperRotationKey, defaultValue = 0f)
    val (savedFlipH) = rememberPreference(WallpaperFlipHKey, defaultValue = false)
    val (savedFlipV) = rememberPreference(WallpaperFlipVKey, defaultValue = false)

    var zoom by remember { mutableFloatStateOf(MinZoom) }
    var centerX by remember { mutableFloatStateOf(0.5f) }
    var centerY by remember { mutableFloatStateOf(0.5f) }
    var blur by remember { mutableStateOf(savedBlur) }
    var brightness by remember { mutableStateOf(savedBrightness) }
    var contrast by remember { mutableStateOf(savedContrast) }
    var saturation by remember { mutableStateOf(savedSaturation) }
    var gray by remember { mutableStateOf(savedGray) }
    // any angle, not just the four square ones: the picture is scaled up as it turns so no corner is ever empty
    var rotation by remember { mutableFloatStateOf(savedRotation) }
    var flipH by remember { mutableStateOf(savedFlipH) }
    var flipV by remember { mutableStateOf(savedFlipV) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var readSaved by remember { mutableStateOf(false) }

    // the saved crop is read back once the picture and the window's ratio are both known: a crop saved before this
    // version (or on a differently shaped window) is pulled to the closest framing that still has the window's ratio
    LaunchedEffect(image, ratio) {
        val picture = image ?: return@LaunchedEffect
        if (readSaved) return@LaunchedEffect
        readSaved = true
        val base = coverCrop(picture.width, picture.height, ratio, MinZoom)
        zoom = if (savedCropW in 0.02f..1f) zoomOf(base.w, savedCropW) else MinZoom
        centerX = (savedCropX + savedCropW / 2f).takeIf { it in 0f..1f } ?: 0.5f
        centerY = (savedCropY + savedCropH / 2f).takeIf { it in 0f..1f } ?: 0.5f
        val framed = coverCrop(picture.width, picture.height, ratio, zoom, centerX, centerY)
        centerX = framed.x + framed.w / 2f
        centerY = framed.y + framed.h / 2f
    }

    val crop = image?.let { picture ->
        coverCrop(picture.width, picture.height, ratio, zoom, centerX, centerY)
    }

    fun apply() {
        val picture = image ?: return
        val framed = coverCrop(picture.width, picture.height, ratio, zoom, centerX, centerY)
        scope.launch {
            context.dataStore.edit {
                it[WallpaperCropXKey] = framed.x
                it[WallpaperCropYKey] = framed.y
                it[WallpaperCropWKey] = framed.w
                it[WallpaperCropHKey] = framed.h
                it[WallpaperBlurKey] = blur
                it[WallpaperBrightnessKey] = brightness
                it[WallpaperContrastKey] = contrast
                it[WallpaperSaturationKey] = saturation
                it[WallpaperGrayKey] = gray
                it[WallpaperRotationKey] = rotation
                it[WallpaperFlipHKey] = flipH
                it[WallpaperFlipVKey] = flipV
            }
            navController.navigateUp()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E10))
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) windowRatio = size.width.toFloat() / size.height
            },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 44.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).clickable { navController.navigateUp() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.p10_we_back), tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Text(
                stringResource(R.string.p10_we_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
        }

        // Patch 12: on a phone on its side the preview keeps more of the height than the controls, so it stays usable
        // while the sliders below it scroll
        val landscape = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
        // the preview is the picture in the app's own frame, so what is here is exactly what the app draws behind every page
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (landscape) 1.4f else 1f)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio.coerceIn(0.3f, 3f))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black)
                    .onSizeChanged { previewSize = it }
                    .pointerInput(ratio) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val picture = image ?: return@detectTransformGestures
                            zoom = (zoom * gestureZoom).coerceIn(MinZoom, MaxZoom)
                            val framed = coverCrop(picture.width, picture.height, ratio, zoom, centerX, centerY)
                            val previewW = previewSize.width.coerceAtLeast(1).toFloat()
                            val previewH = previewSize.height.coerceAtLeast(1).toFloat()
                            // a window that already fills the picture on one side has no room to move on that side
                            val nextX = centerX - pan.x / previewW * framed.w
                            val nextY = centerY - pan.y / previewH * framed.h
                            centerX = nextX.coerceIn(framed.w / 2f, 1f - framed.w / 2f)
                            centerY = nextY.coerceIn(framed.h / 2f, 1f - framed.h / 2f)
                        }
                    },
            ) {
                val picture = image
                if (picture != null && crop != null) {
                    WallpaperCanvas(
                        image = picture,
                        crop = crop,
                        blur = blur,
                        filter = wallpaperFilter(brightness, contrast, saturation, gray),
                        modifier = Modifier.fillMaxSize(),
                        rotation = rotation,
                        flipH = flipH,
                        flipV = flipV,
                    )
                    Text(
                        stringResource(if (zoom > MinZoom + 0.01f) R.string.p11_we_hint_zoom else R.string.p10_we_hint),
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                    )
                } else {
                    Text(stringResource(R.string.p10_we_need_image), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (landscape) 1f else 0.9f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(R.string.p10_we_ratio), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.p11_we_ratio_app, appRatioLabel(ratio)),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
            )
            Text(
                stringResource(R.string.p11_we_ratio_desc),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
            )
            Text(
                stringResource(R.string.p11_we_zoom_value, "${(zoom * 100f).roundToInt()}"),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.p12_we_rotation),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text("${rotation.roundToInt()}°", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
                TextButton(onClick = { rotation = 0f }) { Text(stringResource(R.string.p12_we_rotation_reset)) }
            }
            Slider(
                value = rotation.coerceIn(-180f, 180f),
                onValueChange = { rotation = it.roundToInt().toFloat() },
                valueRange = -180f..180f,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlipChip(
                    label = stringResource(R.string.p12_we_flip_h),
                    selected = flipH,
                    onToggle = { flipH = !flipH },
                    modifier = Modifier.weight(1f),
                )
                FlipChip(
                    label = stringResource(R.string.p12_we_flip_v),
                    selected = flipV,
                    onToggle = { flipV = !flipV },
                    modifier = Modifier.weight(1f),
                )
            }
            EditorSlider(stringResource(R.string.p10_we_blur), blur, 0f..24f, "${blur.toInt()}") { blur = it }
            EditorSlider(stringResource(R.string.p10_we_brightness), brightness, -0.5f..0.5f, "${(brightness * 100).toInt()}%") { brightness = it }
            EditorSlider(stringResource(R.string.p10_we_contrast), contrast, 0.4f..2f, String.format("%.2f", contrast)) { contrast = it }
            EditorSlider(stringResource(R.string.p10_we_saturation), saturation, 0f..2f, String.format("%.2f", saturation)) { saturation = it }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.p10_we_gray), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.p10_we_gray_desc), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                }
                Switch(checked = gray, onCheckedChange = { gray = it })
            }
            Spacer(Modifier.height(8.dp))
        }

        // Patch 13: the two actions used to be small text buttons in the header, where they were easy to miss; they
        // now sit in a bar of their own at the bottom, out of the scrolling list, so they are always in reach
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { navController.navigateUp() },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(R.string.p10_we_cancel), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = { apply() },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(R.string.p10_we_apply), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** "9:19,5" for a window this tall, so the editor says in words what the framing follows */
private fun appRatioLabel(ratio: Float): String {
    if (ratio <= 0.01f) return "9:16"
    val height = 9f / ratio
    val rounded = (height * 10f).roundToInt() / 10f
    val text = if (rounded % 1f == 0f) rounded.toInt().toString() else String.format(Locale.US, "%.1f", rounded).replace('.', ',')
    return "9:$text"
}

@Composable
private fun EditorSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(valueText, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

/** a small on/off pill for the two mirror buttons */
@Composable
private fun FlipChip(label: String, selected: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(label, color = Color.White.copy(alpha = if (selected) 1f else 0.65f), fontSize = 12.sp)
    }
}
