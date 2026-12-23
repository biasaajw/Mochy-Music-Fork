// StudioInCustomise.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.compose.ui.res.stringResource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AppearanceSideKey
import com.mochyy.mochymusic.constants.WallpaperVersionKey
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

/** Undo, redo and reset as icons only, at the top of the Penyesuaian page. */
@Composable
internal fun StudioTopControls(state: StudioState) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StudioIconButton(R.drawable.undo, stringResource(R.string.p10_undo), state.undoStack.isNotEmpty()) { state.undo() }
        StudioIconButton(R.drawable.undo, stringResource(R.string.p10_redo), state.redoStack.isNotEmpty(), flip = true) { state.redo() }
        StudioIconButton(R.drawable.restore, stringResource(R.string.p10_reset), true) { state.resetAll() }
    }
}

@Composable
private fun StudioIconButton(
    iconRes: Int,
    description: String,
    enabled: Boolean,
    flip: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(BackdropRuntime.panelFill(MaterialTheme.colorScheme.surfaceContainerHigh))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.9f else 0.3f),
            modifier = Modifier.size(20.dp).then(if (flip) Modifier.scale(scaleX = -1f, scaleY = 1f) else Modifier),
        )
    }
}

private fun presetMatches(preset: Preset, values: Map<String, String>): Boolean =
    preset.values.all { (id, raw) ->
        val token = AppearanceTokens.byId[id]
        val normalised = token?.let { AppearanceTokens.normalise(it, raw) } ?: raw
        values[id] == normalised
    }

private fun profileMatches(profile: Profile, values: Map<String, String>): Boolean =
    profile.values.isNotEmpty() && profile.values.all { (id, raw) ->
        val token = AppearanceTokens.byId[id]
        val normalised = token?.let { AppearanceTokens.normalise(it, raw) } ?: raw
        values[id] == normalised
    }

/** A collapsible group with its own icon and a soft open/close motion that follows the Animation speed setting. */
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
            .background(
                // the main groups stay a touch more solid than the rows inside them, so the page keeps a clear frame
                BackdropRuntime.panelFill(MaterialTheme.colorScheme.surfaceContainerHigh).let { fill ->
                    if (BackdropRuntime.active) fill.copy(alpha = (fill.alpha + 0.15f).coerceIn(0f, 1f)) else fill
                },
            )
            .graphicsLayer { alpha = if (dimmed) 0.45f else 1f }
            .padding(16.dp),
    ) {
        // Patch 13: only the header opens and closes the group. The tap used to sit on the whole group, so a tap that
        // landed between two controls inside it shut the group and the control looked like it had done nothing.
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)) + fadeIn(),
            exit = shrinkVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f)) + fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) { content() }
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
 * Looks: Latar & panel first, then Warna & tema, both in one section. Only one group stays open at a time, and only
 * one group inside Warna & tema, so the page never turns into a wall of nested toggles.
 */
@Composable
internal fun StudioLooksSection(
    state: StudioState,
    values: Map<String, String>,
    onEditWallpaper: () -> Unit,
) {
    val (side, setSide) = rememberPreference(AppearanceSideKey, defaultValue = "preset")
    val editorialSide = side == "editorial"
    var openTop by rememberSaveable { mutableStateOf("background") }
    // "preset", "performa" or "editorial" inside Warna & tema
    var openTheme by rememberSaveable { mutableStateOf("preset") }
    val bgMode = values["backgroundmode"] ?: "NONE"

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) state.exportTo(uri)
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) state.importFrom(uri)
    }
    // where the picture comes from is asked first: the gallery or the file manager; the editor opens once it is saved
    var wallpaperSourcesOpen by remember { mutableStateOf(false) }
    val wallpaperSources = rememberWallpaperSourceActions { uri ->
        state.setWallpaper(uri) { saved -> if (saved) onEditWallpaper() }
    }
    if (wallpaperSourcesOpen) {
        WallpaperSourceSheet(wallpaperSources, onDismiss = { wallpaperSourcesOpen = false })
    }
    var exportPick by remember { mutableStateOf(false) }
    var managePick by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth()) {
        CustomiseStudioTitle(stringResource(R.string.p10_looks_title), stringResource(R.string.p10_looks_subtitle))

        StudioGroupToggle(
            title = stringResource(R.string.customise_background_panel),
            description = stringResource(R.string.p10_looks_bg_desc),
            iconRes = R.drawable.image,
            open = openTop == "background",
            dimmed = false,
            onToggle = { openTop = if (openTop == "background") "" else "background" },
        ) {
            StudioTokenRows(listOf("backgroundmode"), state, values)

            if (bgMode != "NONE") {
                // Dim the background sits right under App background
                StudioTokenRows(listOf("bgdim"), state, values)
            }
            if (bgMode == "GRADIENT") {
                StudioTokenRows(listOf("bgcolora", "bgcolorb", "bgdirection"), state, values)
            }
            if (bgMode == "WALLPAPER") {
                val (wallpaperVersion) = rememberPreference(WallpaperVersionKey, defaultValue = 0L)
                SettingsSection(
                    null,
                    listOf(
                        SettingsItem(
                            title = { Text(stringResource(R.string.p10_wallpaper_choose)) },
                            descriptionText = stringResource(R.string.p10_wallpaper_choose_desc),
                            icon = painterResource(R.drawable.image),
                            iconShape = CircleShape,
                            highlightKey = "Choose wallpaper",
                            searchText = "Choose wallpaper picture background",
                            onClick = { wallpaperSourcesOpen = true },
                        ),
                        SettingsItem(
                            title = { Text(stringResource(R.string.p10_wallpaper_edit)) },
                            descriptionText = if (wallpaperVersion > 0L) stringResource(R.string.p10_wallpaper_edit_desc) else stringResource(R.string.p10_wallpaper_edit_need_pick),
                            icon = painterResource(R.drawable.edit),
                            iconShape = CircleShape,
                            highlightKey = "Edit wallpaper",
                            searchText = "Edit wallpaper crop blur filter background",
                            onClick = onEditWallpaper,
                        ),
                    ),
                )
            }
            if (bgMode != "NONE") {
                StudioBackdropCards(bgMode)
            }
        }

        Spacer(Modifier.height(4.dp))

        StudioGroupToggle(
            title = stringResource(R.string.customise_theme_colors),
            description = stringResource(R.string.p10_looks_theme_desc),
            iconRes = R.drawable.palette,
            open = openTop == "theme",
            dimmed = false,
            onToggle = { openTop = if (openTop == "theme") "" else "theme" },
        ) {
            StudioGroupToggle(
                title = stringResource(R.string.p10_looks_preset_title),
                description = stringResource(R.string.p10_preset_group_desc),
                iconRes = R.drawable.palette,
                open = openTheme == "preset",
                dimmed = editorialSide,
                onToggle = {
                    if (editorialSide) setSide("preset")
                    openTheme = if (openTheme == "preset") "" else "preset"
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
                    state.profiles.profiles.forEach { profile ->
                        StudioSwitchCard(
                            title = profile.name,
                            on = profileMatches(profile, values),
                            description = stringResource(R.string.p10_preset_count, profile.values.size),
                            onToggle = {
                                setSide("preset")
                                state.applyProfile(profile)
                            },
                        )
                    }
                    SettingsSection(
                        null,
                        listOf(
                            SettingsItem(
                                title = { Text(stringResource(R.string.p10_preset_add)) },
                                descriptionText = stringResource(R.string.p10_preset_add_desc),
                                icon = painterResource(R.drawable.palette),
                                iconShape = CircleShape,
                                highlightKey = "Tambah preset",
                                searchText = "add custom preset save look profile new",
                                onClick = { state.naming = Naming(NameKind.New, null) },
                            ),
                            SettingsItem(
                                title = { Text(stringResource(R.string.p10_preset_import)) },
                                descriptionText = stringResource(R.string.p10_preset_import_desc),
                                icon = painterResource(R.drawable.palette),
                                iconShape = CircleShape,
                                highlightKey = "Import appearance profile",
                                searchText = "Import appearance profile file",
                                onClick = { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                            ),
                            SettingsItem(
                                title = { Text(stringResource(R.string.p10_preset_export)) },
                                descriptionText = stringResource(R.string.p10_preset_export_desc),
                                icon = painterResource(R.drawable.palette),
                                iconShape = CircleShape,
                                highlightKey = "Ekspor profil",
                                searchText = "Export appearance profile file",
                                onClick = { exportPick = true },
                            ),
                            SettingsItem(
                                title = { Text(stringResource(R.string.p10_preset_manage)) },
                                descriptionText = stringResource(R.string.p10_preset_manage_desc),
                                icon = painterResource(R.drawable.palette),
                                iconShape = CircleShape,
                                highlightKey = "Kelola preset",
                                searchText = "manage presets rename duplicate delete",
                                onClick = { managePick = true },
                            ),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            StudioGroupToggle(
                title = "Performa",
                description = stringResource(R.string.p10_performa_group_desc),
                iconRes = R.drawable.speed,
                open = openTheme == "performa",
                dimmed = editorialSide,
                onToggle = {
                    if (editorialSide) setSide("preset")
                    openTheme = if (openTheme == "performa") "" else "performa"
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
                description = stringResource(R.string.p10_editorial_desc),
                iconRes = R.drawable.discover_tune,
                open = openTheme == "editorial",
                dimmed = !editorialSide,
                onToggle = {
                    if (!editorialSide) setSide("editorial")
                    openTheme = if (openTheme == "editorial") "" else "editorial"
                },
            ) {
                StudioAdvanceBlock("Latar warna advance", listOf("palettemode", "palettebackground"), state, values)
                StudioAdvanceBlock("Latar panel advance", listOf("palettepanel", "paletteaccent", "palettesecondary", "palettetext", "accent"), state, values)
                StudioAdvanceBlock("Navigasi ramping", listOf("slimnavbar"), state, values)
                StudioAdvanceBlock("Advance kustomisasi lainnya", listOf("dynamictheme", "pureblack"), state, values)
            }
        }
    }

    StudioProfileDialogs(
        state,
        onExport = { profile ->
            state.exportTarget = profile
            exportPicker.launch("mochy-appearance.json")
        },
        exportPick = exportPick,
        onExportPick = { exportPick = it },
        managePick = managePick,
        onManagePick = { managePick = it },
    )
}

/** Dialogs for saved presets: menu, name, import preview, and choosing which preset to export. */
@Composable
private fun StudioProfileDialogs(
    state: StudioState,
    onExport: (Profile) -> Unit,
    exportPick: Boolean,
    onExportPick: (Boolean) -> Unit,
    managePick: Boolean,
    onManagePick: (Boolean) -> Unit,
) {
    state.menuFor?.let { profile ->
        AlertDialog(
            onDismissRequest = { state.menuFor = null },
            title = { Text(profile.name) },
            text = {
                Column {
                    TextButton(onClick = { state.menuFor = null; state.applyProfile(profile) }) { Text(stringResource(R.string.p10_preset_apply)) }
                    TextButton(onClick = { state.menuFor = null; state.naming = Naming(NameKind.Duplicate, profile) }) { Text(stringResource(R.string.p10_preset_duplicate)) }
                    TextButton(onClick = { state.menuFor = null; state.naming = Naming(NameKind.Rename, profile) }) { Text(stringResource(R.string.p10_preset_rename)) }
                    TextButton(onClick = {
                        state.menuFor = null
                        onExport(profile)
                    }) { Text(stringResource(R.string.p10_preset_export_file)) }
                    TextButton(onClick = { state.menuFor = null; state.delete(profile) }) { Text(stringResource(R.string.p10_preset_delete)) }
                }
            },
            confirmButton = { TextButton(onClick = { state.menuFor = null }) { Text(stringResource(R.string.p10_preset_close)) } },
        )
    }

    if (managePick) {
        AlertDialog(
            onDismissRequest = { onManagePick(false) },
            title = { Text(stringResource(R.string.p12_studio_manage_presets)) },
            text = {
                Column {
                    if (state.profiles.profiles.isEmpty()) {
                        Text(stringResource(R.string.p10_preset_manage_empty))
                    } else {
                        state.profiles.profiles.forEach { profile ->
                            TextButton(onClick = {
                                onManagePick(false)
                                state.menuFor = profile
                            }) { Text(profile.name) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onManagePick(false) }) { Text(stringResource(R.string.p10_preset_close)) } },
        )
    }

    if (exportPick) {
        AlertDialog(
            onDismissRequest = { onExportPick(false) },
            title = { Text(stringResource(R.string.p10_preset_export)) },
            text = {
                Column {
                    if (state.profiles.profiles.isEmpty()) {
                        Text(stringResource(R.string.p10_preset_no_saved))
                    } else {
                        state.profiles.profiles.forEach { profile ->
                            TextButton(onClick = {
                                onExportPick(false)
                                onExport(profile)
                            }) { Text(profile.name) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onExportPick(false) }) { Text(stringResource(R.string.p10_preset_close)) } },
        )
    }

    state.naming?.let { naming ->
        val defaultName = when (naming.kind) {
            NameKind.New -> stringResource(R.string.p10_preset_new_default)
            NameKind.Rename -> naming.profile?.name.orEmpty()
            NameKind.Duplicate -> naming.profile?.name.orEmpty() + stringResource(R.string.p10_preset_copy_suffix)
        }
        var text by remember(naming) { mutableStateOf(defaultName) }
        AlertDialog(
            onDismissRequest = { state.naming = null },
            title = { Text(stringResource(R.string.p10_preset_name_title)) },
            text = {
                Column {
                    OutlinedTextField(value = text, onValueChange = { text = it.take(60) }, singleLine = true)
                    Text(
                        stringResource(R.string.p10_preset_name_note),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { state.confirmName(naming, text.trim()) }) { Text(stringResource(R.string.p10_preset_save)) } },
            dismissButton = { TextButton(onClick = { state.naming = null }) { Text(stringResource(R.string.p10_preset_cancel)) } },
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
            confirmButton = { TextButton(onClick = { state.confirmImport(true) }) { Text(stringResource(R.string.p12_studio_add_apply)) } },
            dismissButton = {
                Row {
                    TextButton(onClick = { state.confirmImport(false) }) { Text(stringResource(R.string.p12_studio_add_only)) }
                    TextButton(onClick = { state.importing = null }) { Text(stringResource(R.string.p10_preset_cancel)) }
                }
            },
        )
    }
}
