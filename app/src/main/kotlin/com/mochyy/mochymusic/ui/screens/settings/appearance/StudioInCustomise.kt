// StudioInCustomise.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AppearanceSideKey
import com.mochyy.mochymusic.ui.component.SettingsItem
import com.mochyy.mochymusic.ui.screens.settings.SettingsSection
import com.mochyy.mochymusic.ui.theme.BackdropRuntime
import com.mochyy.mochymusic.ui.theme.CircleShape
import com.mochyy.mochymusic.utils.rememberPreference

/**
 * The Appearance Studio's controls, now living inside the Customisation page (patch 9).
 *
 * The old studio page showed every look setting a second time; these helpers render each one exactly once, in the
 * Customisation section it belongs to. Warna & tema keeps its own tree: Looks preset, Performa, and Editorial dan
 * advance, the last two sides dimming and switching each other off.
 */

@Composable
private fun CustomiseStudioTitle(title: String, subtitle: String? = null) {
    Column(Modifier.padding(start = 2.dp, end = 2.dp, bottom = 10.dp)) {
        Text(
            text = title,
            fontFamily = com.mochyy.mochymusic.ui.theme.InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            letterSpacing = (-0.05).em,
            color = Color.White,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

internal fun tokenIconRes(id: String): Int = when (id) {
    "textscale", "uiscale", "lyricstextsize", "lyricslinespacing" -> R.drawable.discover_tune
    "cornerscale", "coverrounding" -> R.drawable.crop
    "playerbackground", "flagshipbackground", "bottombar" -> R.drawable.gradient
    "highrefreshrate", "animationspeed", "animations" -> R.drawable.speed
    "lyricsbloom", "lyricsglow", "lyricssoftlight", "lyricsmotion", "floatinglyrics" -> R.drawable.lyrics
    "panelopacity", "backdrop" -> R.drawable.contrast
    "backgroundmode", "bgcolora", "bgcolorb", "bgdirection", "bgdim" -> R.drawable.image
    "palettemode", "paletteaccent", "palettesecondary", "palettebackground", "palettepanel", "palettetext", "accent" -> R.drawable.palette
    "darkmode" -> R.drawable.bedtime
    "slimnavbar", "playernavbar", "playerstatusbar" -> R.drawable.nav_bar
    "dynamictheme", "pureblack" -> R.drawable.tune
    else -> R.drawable.palette
}

/** Renders the given studio token ids as settings rows, the way the old studio page drew them. */
@Composable
internal fun StudioTokenRows(ids: List<String>, state: StudioState, values: Map<String, String>) {
    val items = ArrayList<SettingsItem>()
    ids.forEach { id ->
        val token = AppearanceTokens.byId[id]
        if (token != null) {
            // a small animated wireframe preview rides at the end of each row, one look per setting;
            // rows that already carry a switch keep it, the preview sits just before it
            val previewKind = com.mochyy.mochymusic.ui.screens.gesture.miniPreviewKindFor(id)
            val base = tokenItem(token, state, values, state.level)
            val original = base.trailingContent
            items.add(
                base.copy(
                    trailingContent = {
                        if (original != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.mochyy.mochymusic.ui.screens.gesture.CustomiseMiniPreview(kind = previewKind)
                                original()
                            }
                        } else {
                            com.mochyy.mochymusic.ui.screens.gesture.CustomiseMiniPreview(kind = previewKind)
                        }
                    },
                ),
            )
        }
    }
    SettingsSection(null, items)
}

/** Undo, redo, reset, and the detail level, at the top of the Customisation page. */
@Composable
internal fun StudioTopControls(state: StudioState) {
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Detail",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(end = 4.dp),
            )
            Pills(StudioLevel.entries.map { it.name to it.label }, state.level.name) {
                state.level = StudioLevel.valueOf(it)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(enabled = state.undoStack.isNotEmpty(), onClick = { state.undo() }) { Text("Urungkan") }
            TextButton(enabled = state.redoStack.isNotEmpty(), onClick = { state.redo() }) { Text("Ulangi") }
            TextButton(enabled = true, onClick = { state.resetAll() }) { Text("Reset ke bawaan Mochy") }
        }
    }
}

private fun presetMatches(preset: Preset, values: Map<String, String>): Boolean =
    preset.values.all { (id, raw) ->
        val token = AppearanceTokens.byId[id]
        val normalised = token?.let { AppearanceTokens.normalise(it, raw) } ?: raw
        values[id] == normalised
    }

/** A collapsible group with its own icon and the built-in setting animation. */
@Composable
private fun StudioGroupToggle(
    title: String,
    description: String,
    iconRes: Int,
    open: Boolean,
    dimmed: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "studioGroupChevron",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(BackdropRuntime.panelFill(MaterialTheme.colorScheme.surfaceContainerHigh))
            .graphicsLayer { alpha = if (dimmed) 0.45f else 1f }
            .clickable(onClick = onToggle)
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(BackdropRuntime.panelFill(MaterialTheme.colorScheme.surfaceContainerHighest)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            Icon(
                painter = painterResource(R.drawable.expand_more),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp).rotate(rotation),
            )
        }
        if (open) {
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StudioAdvanceBlock(title: String, ids: List<String>, state: StudioState, values: Map<String, String>) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
        )
        StudioTokenRows(ids, state, values)
    }
}

/**
 * Warna & tema: Looks preset (each preset a toggle, clicked to apply), Performa (same), and Editorial dan advance.
 * Turning Editorial dan advance on dims Looks preset and Performa; turning either of those on dims Editorial again.
 */
@Composable
internal fun StudioThemeSection(state: StudioState, values: Map<String, String>) {
    val (side, setSide) = rememberPreference(AppearanceSideKey, defaultValue = "preset")
    val editorialSide = side == "editorial"
    var looksOpen by rememberSaveable { mutableStateOf(false) }
    var performaOpen by rememberSaveable { mutableStateOf(false) }
    var editorialOpen by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth()) {
        CustomiseStudioTitle("Warna & tema", "Look siap pakai, atau atur warna dan latarnya sendiri.")

        StudioGroupToggle(
            title = "Looks preset",
            description = "Look siap pakai — klik untuk memakainya. Meredup saat Editorial dan advance menyala.",
            iconRes = R.drawable.palette,
            open = looksOpen,
            dimmed = editorialSide,
            onToggle = {
                if (editorialSide) {
                    setSide("preset")
                    looksOpen = true
                } else {
                    looksOpen = !looksOpen
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppearancePresets.looks.forEach { preset ->
                    StudioSwitchCard(
                        title = preset.name,
                        on = presetMatches(preset, values),
                        description = preset.description,
                        onToggle = {
                            setSide("preset")
                            state.applyPreset(preset)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        StudioGroupToggle(
            title = "Performa",
            description = "Preset kecepatan dan efek. Meredup saat Editorial dan advance menyala.",
            iconRes = R.drawable.speed,
            open = performaOpen,
            dimmed = editorialSide,
            onToggle = {
                if (editorialSide) {
                    setSide("preset")
                    performaOpen = true
                } else {
                    performaOpen = !performaOpen
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppearancePresets.performance.forEach { preset ->
                    StudioSwitchCard(
                        title = preset.name,
                        on = presetMatches(preset, values),
                        description = preset.description,
                        onToggle = {
                            setSide("preset")
                            state.applyPreset(preset)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        StudioGroupToggle(
            title = "Editorial dan advance",
            description = "Warna latar dan panel, navigasi ramping, dan kustomisasi lanjutan. Mati saat Looks preset dan Performa menyala.",
            iconRes = R.drawable.discover_tune,
            open = editorialOpen,
            dimmed = !editorialSide,
            onToggle = {
                if (!editorialSide) {
                    setSide("editorial")
                    editorialOpen = true
                } else {
                    editorialOpen = !editorialOpen
                }
            },
        ) {
            StudioAdvanceBlock("Latar warna advance", listOf("palettemode", "palettebackground", "bgcolora", "bgcolorb", "bgdirection", "bgdim"), state, values)
            StudioAdvanceBlock("Latar panel advance", listOf("palettepanel", "paletteaccent", "palettesecondary", "palettetext", "accent", "darkmode"), state, values)
            StudioAdvanceBlock("Navigasi ramping", listOf("slimnavbar"), state, values)
            StudioAdvanceBlock("Advance kustomisasi lainnya", listOf("dynamictheme", "pureblack"), state, values)
        }
    }
}

/** Latar & panel: App background, the wallpaper rows, and the readability cards right under App background. */
@Composable
internal fun StudioBackgroundSection(state: StudioState, values: Map<String, String>) {
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) state.setWallpaper(uri)
    }
    val bgMode = values["backgroundmode"] ?: "NONE"
    Column(Modifier.fillMaxWidth()) {
        CustomiseStudioTitle("Latar & panel", "Wallpaper, gradien, dan seberapa tembus kartu di atasnya.")

        StudioTokenRows(listOf("backgroundmode"), state, values)

        // the readability cards sit right under App background, and only while Wallpaper is chosen
        if (bgMode == "WALLPAPER") {
            ReadabilityStudioSection()
        }

        SettingsSection(
            null,
            listOf(
                SettingsItem(
                    title = { Text("Pilih gambar wallpaper") },
                    descriptionText = "Dipakai saat App background = Wallpaper. Gambar hanya tersimpan di ponsel ini.",
                    icon = painterResource(R.drawable.image),
                    iconShape = CircleShape,
                    highlightKey = "Choose wallpaper",
                    searchText = "Choose wallpaper picture background",
                    onClick = { wallpaperPicker.launch(arrayOf("image/*")) },
                ),
                SettingsItem(
                    title = { Text("Hapus gambar wallpaper") },
                    icon = painterResource(R.drawable.restore),
                    iconShape = CircleShape,
                    highlightKey = "Remove wallpaper",
                    searchText = "Remove wallpaper picture",
                    onClick = { state.removeWallpaper() },
                ),
            ),
        )

        StudioTokenRows(listOf("panelopacity"), state, values)
    }
}

/** Profil tampilan: saved looks, import, and the dialogs that belong to them. */
@Composable
internal fun StudioProfilesSection(state: StudioState) {
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) state.exportTo(uri)
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) state.importFrom(uri)
    }
    Column(Modifier.fillMaxWidth()) {
        CustomiseStudioTitle("Profil tampilan", "Simpan look, pindah antar profil, atau bawa ke perangkat lain.")
        SettingsSection(null, profileItems(state, state.level) { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) })
    }

    state.menuFor?.let { profile ->
        AlertDialog(
            onDismissRequest = { state.menuFor = null },
            title = { Text(profile.name) },
            text = {
                Column {
                    TextButton(onClick = { state.menuFor = null; state.applyProfile(profile) }) { Text("Terapkan") }
                    TextButton(onClick = { state.menuFor = null; state.naming = Naming(NameKind.Duplicate, profile) }) { Text("Duplikat") }
                    TextButton(onClick = { state.menuFor = null; state.naming = Naming(NameKind.Rename, profile) }) { Text("Ganti nama") }
                    TextButton(onClick = {
                        state.menuFor = null
                        state.exportTarget = profile
                        exportPicker.launch("mochy-appearance.json")
                    }) { Text("Ekspor ke file") }
                    TextButton(onClick = { state.menuFor = null; state.delete(profile) }) { Text("Hapus") }
                }
            },
            confirmButton = { TextButton(onClick = { state.menuFor = null }) { Text("Tutup") } },
        )
    }

    state.naming?.let { naming ->
        var text by remember(naming) {
            mutableStateOf(
                when (naming.kind) {
                    NameKind.New -> "Look saya"
                    NameKind.Rename -> naming.profile?.name.orEmpty()
                    NameKind.Duplicate -> naming.profile?.name.orEmpty() + " salinan"
                },
            )
        }
        AlertDialog(
            onDismissRequest = { state.naming = null },
            title = { Text("Nama profil") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it.take(60) }, singleLine = true) },
            confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { state.confirmName(naming, text.trim()) }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { state.naming = null }) { Text("Batal") } },
        )
    }

    state.importing?.let { found ->
        AlertDialog(
            onDismissRequest = { state.importing = null },
            title = { Text(found.name) },
            text = {
                Text(
                    "${found.values.size} setelan bisa dipakai" +
                        (if (found.ignored > 0) ", ${found.ignored} dilewati karena versi ini tidak mengenalnya atau nilainya di luar batas." else ".") +
                        " Belum ada yang diterapkan sampai Anda memilih.",
                )
            },
            confirmButton = { TextButton(onClick = { state.confirmImport(true) }) { Text("Tambah dan terapkan") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { state.confirmImport(false) }) { Text("Tambah saja") }
                    TextButton(onClick = { state.importing = null }) { Text("Batal") }
                }
            },
        )
    }
}
