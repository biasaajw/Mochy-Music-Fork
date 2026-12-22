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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.datastore.preferences.core.edit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.WallpaperBlurKey
import com.mochyy.mochymusic.constants.WallpaperBrightnessKey
import com.mochyy.mochymusic.constants.WallpaperContrastKey
import com.mochyy.mochymusic.constants.WallpaperCropHKey
import com.mochyy.mochymusic.constants.WallpaperCropWKey
import com.mochyy.mochymusic.constants.WallpaperCropXKey
import com.mochyy.mochymusic.constants.WallpaperCropYKey
import com.mochyy.mochymusic.constants.WallpaperGrayKey
import com.mochyy.mochymusic.constants.WallpaperSaturationKey
import com.mochyy.mochymusic.ui.theme.AppWallpaper
import com.mochyy.mochymusic.ui.theme.WallpaperCanvas
import com.mochyy.mochymusic.ui.theme.wallpaperCropOf
import com.mochyy.mochymusic.ui.theme.wallpaperFilter
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val WallpaperEditorRoute = "wallpaper_editor"

/**
 * The wallpaper editor: the preview sits large at the top and is the before-apply view itself. Pinch and drag to
 * pick the part of the picture that fills the screen, choose a ratio, blur it and tune the colour, then Terapkan.
 */
@Composable
fun WallpaperEditorScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val screenRatio = (configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.toFloat().coerceAtLeast(1f))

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

    var cropX by remember { mutableStateOf(savedCropX) }
    var cropY by remember { mutableStateOf(savedCropY) }
    var cropW by remember { mutableStateOf(savedCropW) }
    var cropH by remember { mutableStateOf(savedCropH) }
    var blur by remember { mutableStateOf(savedBlur) }
    var brightness by remember { mutableStateOf(savedBrightness) }
    var contrast by remember { mutableStateOf(savedContrast) }
    var saturation by remember { mutableStateOf(savedSaturation) }
    var gray by remember { mutableStateOf(savedGray) }
    // pixel ratio of the locked crop, 0 when free
    var lockedRatio by remember { mutableStateOf(0f) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }

    fun applyAspect(ratio: Float) {
        lockedRatio = ratio
        val img = image
        val imgRatio = if (img != null) img.width.toFloat() / img.height.coerceAtLeast(1) else 1f
        // crop fractions whose pixel size matches the wanted ratio
        val w: Float
        val h: Float
        if (ratio > imgRatio) {
            w = 1f
            h = (imgRatio / ratio).coerceIn(0.05f, 1f)
        } else {
            h = 1f
            w = (ratio / imgRatio).coerceIn(0.05f, 1f)
        }
        val oldCx = cropX + cropW / 2f
        val oldCy = cropY + cropH / 2f
        cropW = w
        cropH = h
        cropX = (oldCx - w / 2f).coerceIn(0f, 1f - w)
        cropY = (oldCy - h / 2f).coerceIn(0f, 1f - h)
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0E0E10))) {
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
            TextButton(onClick = { navController.navigateUp() }) { Text(stringResource(R.string.p10_we_cancel)) }
            TextButton(onClick = {
                scope.launch {
                    context.dataStore.edit {
                        it[WallpaperCropXKey] = cropX
                        it[WallpaperCropYKey] = cropY
                        it[WallpaperCropWKey] = cropW
                        it[WallpaperCropHKey] = cropH
                        it[WallpaperBlurKey] = blur
                        it[WallpaperBrightnessKey] = brightness
                        it[WallpaperContrastKey] = contrast
                        it[WallpaperSaturationKey] = saturation
                        it[WallpaperGrayKey] = gray
                    }
                    navController.navigateUp()
                }
            }) { Text(stringResource(R.string.p10_we_apply)) }
        }

        // the preview is also the before-apply view: what you see here is what the app uses
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black)
                .onSizeChanged { previewSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val img = image ?: return@detectTransformGestures
                        val newW = (cropW / zoom).coerceIn(0.05f, 1f)
                        val newH = if (lockedRatio > 0f) {
                            (newW * (img.height / img.width.toFloat()) * lockedRatio).coerceIn(0.05f, 1f)
                        } else {
                            (cropH / zoom).coerceIn(0.05f, 1f)
                        }
                        val w = if (lockedRatio > 0f) {
                            // keep the locked ratio after clamping the height
                            val imgRatio = img.width.toFloat() / img.height
                            (newH / imgRatio * lockedRatio).let { candidate ->
                                if (candidate > newW) newW else candidate
                            }
                        } else newW
                        val cx = cropX + cropW / 2f
                        val cy = cropY + cropH / 2f
                        val previewW = previewSize.width.coerceAtLeast(1).toFloat()
                        val previewH = previewSize.height.coerceAtLeast(1).toFloat()
                        // dragging the picture right moves the crop window left
                        val dx = -pan.x / previewW * cropW
                        val dy = -pan.y / previewH * cropH
                        val next = wallpaperCropOf(cx + dx - w / 2f, cy + dy - newH / 2f, w, newH)
                        cropX = next.x
                        cropY = next.y
                        cropW = next.w
                        cropH = next.h
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val img = image
            if (img != null) {
                WallpaperCanvas(
                    image = img,
                    crop = wallpaperCropOf(cropX, cropY, cropW, cropH),
                    blur = blur,
                    filter = wallpaperFilter(brightness, contrast, saturation, gray),
                    modifier = Modifier.fillMaxSize(),
                )
                Text(
                    stringResource(R.string.p10_we_hint),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                )
            } else {
                Text(stringResource(R.string.p10_we_need_image), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(R.string.p10_we_ratio), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    stringResource(R.string.p10_we_free) to 0f,
                    stringResource(R.string.p10_we_screen) to screenRatio,
                    "1:1" to 1f,
                    "4:3" to 4f / 3f,
                    "16:9" to 16f / 9f,
                    "9:16" to 9f / 16f,
                ).forEach { (label, ratio) ->
                    val selected = if (ratio == 0f) lockedRatio == 0f else kotlin.math.abs(lockedRatio - ratio) < 0.01f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color(0xFF1C1C1E))
                            .clickable { if (ratio == 0f) lockedRatio = 0f else applyAspect(ratio) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            fontSize = 11.sp,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(alpha = 0.8f),
                        )
                    }
                }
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
    }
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
