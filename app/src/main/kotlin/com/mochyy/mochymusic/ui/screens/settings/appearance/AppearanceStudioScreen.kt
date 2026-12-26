// AppearanceStudioScreen.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.BackgroundModeKey
import com.mochyy.mochymusic.constants.WallpaperVersionKey
import com.mochyy.mochymusic.modules.security.SafeAppSettings
import com.mochyy.mochymusic.ui.component.DefaultPlayerSeekBarSlider
import com.mochyy.mochymusic.ui.component.SettingsItem
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.screens.settings.SettingsSection
import com.mochyy.mochymusic.ui.screens.settings.switchItem
import com.mochyy.mochymusic.ui.theme.AppWallpaper
import com.mochyy.mochymusic.ui.theme.CircleShape
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

const val AppearanceStudioRoute = "appearance_studio"

internal class Change(val id: String, val old: String, val new: String)

internal class Action(val changes: List<Change>, val at: Long)

internal enum class NameKind { New, Rename, Duplicate }

internal class Naming(val kind: NameKind, val profile: Profile?)

/**
 * Everything the page does. A change is written straight to the settings the app already reads, so the whole app shows it at
 * once (that is the live preview); the look the page was opened with is kept as a backup so Discard can put it back, and
 * every change is remembered one by one for Undo and Redo.
 */
@Stable
internal class StudioState(private val context: Context, private val scope: CoroutineScope) {
    // kept in the settings instead of only in memory: leaving the page used to drop the user back to Basic and
    // made them open every card again just to see the same settings
    var level: StudioLevel
        get() = levelValue
        set(value) {
            levelValue = value
            scope.launch { context.dataStore.edit { it[com.mochyy.mochymusic.constants.StudioLevelKey] = value.name } }
        }
    private var levelValue by mutableStateOf(StudioLevel.Basic)
    var profiles by mutableStateOf(ProfilesState())
    var backup by mutableStateOf<Map<String, String>?>(null)
    var leftover by mutableStateOf<Map<String, String>?>(null)
    var menuFor by mutableStateOf<Profile?>(null)
    var naming by mutableStateOf<Naming?>(null)
    var importing by mutableStateOf<ImportPreview?>(null)
    var exportTarget: Profile? = null
    val undoStack = mutableStateListOf<Action>()
    val redoStack = mutableStateListOf<Action>()
    private val pending = HashMap<String, Job>()

    private fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    private fun newId() = "p" + System.currentTimeMillis().toString(36) + (100..999).random()

    suspend fun start() {
        profiles = AppearanceStore.loadProfiles(context)
        levelValue = runCatching {
            StudioLevel.valueOf(
                context.dataStore.data.first()[com.mochyy.mochymusic.constants.StudioLevelKey]
                    ?: StudioLevel.Basic.name,
            )
        }.getOrDefault(StudioLevel.Basic)
        val stored = AppearanceStore.loadBackup(context)
        val now = AppearanceStore.snapshot(context)
        backup = now
        // every tap and every finished drag is written at once, so there is never anything half applied to ask about;
        // the backup is kept only so Undo has a place to step back to
        AppearanceStore.saveBackup(context, now)
    }

    fun keepLeftover() {
        leftover = null
        scope.launch { backup?.let { AppearanceStore.saveBackup(context, it) } }
    }

    fun discardLeftover() {
        val stored = leftover ?: return
        leftover = null
        scope.launch {
            AppearanceStore.write(context, stored)
            backup = stored
            AppearanceStore.saveBackup(context, stored)
        }
    }

    private fun record(action: Action) {
        val last = undoStack.lastOrNull()
        val same = last != null && last.changes.size == 1 && action.changes.size == 1 &&
            last.changes[0].id == action.changes[0].id && action.at - last.at < 1500
        if (same && last != null) {
            // a slider dragged for a while is one step to undo, not one for every position it passed
            undoStack[undoStack.lastIndex] = Action(listOf(Change(last.changes[0].id, last.changes[0].old, action.changes[0].new)), action.at)
        } else {
            undoStack += action
        }
        while (undoStack.size > 100) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun change(token: Token, raw: String, debounceMs: Long = 0L) {
        val value = AppearanceTokens.normalise(token, raw) ?: return
        pending[token.id]?.cancel()
        pending[token.id] = scope.launch {
            if (debounceMs > 0) delay(debounceMs)
            val old = AppearanceStore.read(context, token)
            if (old == value) return@launch
            AppearanceStore.write(context, mapOf(token.id to value))
            record(Action(listOf(Change(token.id, old, value)), System.currentTimeMillis()))
        }
    }

    // several settings as one step, so one Undo takes the whole preset or reset back
    fun batch(values: Map<String, String>): Job = scope.launch {
        val before = AppearanceStore.snapshot(context)
        val written = AppearanceStore.write(context, values)
        val changes = written.mapNotNull { (id, value) -> before[id]?.takeIf { it != value }?.let { Change(id, it, value) } }
        if (changes.isNotEmpty()) record(Action(changes, System.currentTimeMillis()))
    }

    fun undo() {
        val action = undoStack.removeLastOrNull() ?: return
        scope.launch {
            AppearanceStore.write(context, action.changes.associate { it.id to it.old })
            redoStack += action
        }
    }

    fun redo() {
        val action = redoStack.removeLastOrNull() ?: return
        scope.launch {
            AppearanceStore.write(context, action.changes.associate { it.id to it.new })
            undoStack += action
        }
    }

    private suspend fun persist(state: ProfilesState) {
        profiles = state
        AppearanceStore.saveProfiles(context, state)
    }

    // keeps the look: saved into the active profile (or a new one when there is none yet) and the backup moves up to it
    fun apply() {
        // Auto-apply: called silently on change / exit without requiring a dedicated Apply button
        scope.launch {
            val now = AppearanceStore.snapshot(context)
            val state = profiles
            val active = state.profiles.firstOrNull { it.id == state.active }
            val time = System.currentTimeMillis()
            val next = if (active != null) {
                state.copy(profiles = state.profiles.map { if (it.id == active.id) it.copy(values = now, updated = time) else it })
            } else {
                val created = Profile(newId(), "My look", null, now, time)
                state.copy(profiles = state.profiles + created, active = created.id)
            }
            persist(next)
            backup = now
            AppearanceStore.saveBackup(context, now)
            undoStack.clear()
            redoStack.clear()
        }
    }

    fun discard() {
        // Replaced Discard behavior with Reset to Mochy's default appearance (still undoable in session)
        resetAll()
    }

    fun applyPreset(preset: Preset) {
        batch(preset.values)
        toast(context.getString(R.string.p12_profile_applied, preset.name))
    }

    fun applyProfile(profile: Profile) {
        scope.launch {
            batch(profile.values).join()
            persist(profiles.copy(active = profile.id))
            val now = AppearanceStore.snapshot(context)
            backup = now
            AppearanceStore.saveBackup(context, now)
            undoStack.clear()
            redoStack.clear()
            toast(context.getString(R.string.p12_profile_applied, profile.name))
        }
    }

    fun confirmName(naming: Naming, name: String) {
        this.naming = null
        if (name.isBlank()) return
        scope.launch {
            val time = System.currentTimeMillis()
            when (naming.kind) {
                NameKind.New -> {
                    val created = Profile(newId(), name, null, AppearanceStore.snapshot(context), time)
                    persist(profiles.copy(profiles = profiles.profiles + created, active = created.id))
                }
                NameKind.Duplicate -> naming.profile?.let { source ->
                    val created = source.copy(id = newId(), name = name, updated = time)
                    persist(profiles.copy(profiles = profiles.profiles + created))
                }
                NameKind.Rename -> naming.profile?.let { source ->
                    persist(profiles.copy(profiles = profiles.profiles.map { if (it.id == source.id) it.copy(name = name, updated = time) else it }))
                }
            }
        }
    }

    fun delete(profile: Profile) {
        scope.launch {
            val left = profiles.profiles.filter { it.id != profile.id }
            persist(ProfilesState(left, profiles.active?.takeIf { active -> left.any { it.id == active } }))
        }
    }

    fun resetAll() {
        batch(AppearanceTokens.all.associate { it.id to AppearanceTokens.default(it) })
        toast(context.getString(R.string.p12_appearance_reset_done))
    }

    // the picture is saved as one shrunk file in the app's storage and the background switches to it; it is not part of profiles or exported files
    fun setWallpaper(uri: Uri, onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AppWallpaper.save(context, uri) }
            if (saved) {
                context.dataStore.edit {
                    it[WallpaperVersionKey] = System.currentTimeMillis()
                    it[BackgroundModeKey] = "WALLPAPER"
                }
                toast(context.getString(R.string.p11_wallpaper_set))
            } else {
                // a file picked from a folder can be a broken picture or not a picture at all
                toast(context.getString(R.string.p11_wallpaper_failed))
            }
            onDone(saved)
        }
    }

    fun removeWallpaper() {
        scope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AppWallpaper.delete(context) }
            context.dataStore.edit {
                it[WallpaperVersionKey] = System.currentTimeMillis()
                if (it[BackgroundModeKey] == "WALLPAPER") it[BackgroundModeKey] = "NONE"
            }
            toast(context.getString(R.string.p12_wallpaper_removed))
        }
    }

    fun exportTo(uri: Uri) {
        val profile = exportTarget ?: return
        scope.launch { toast(AppearanceStore.export(context, uri, profile).fold({ "Profile saved to the file" }, { it.message ?: "Could not save" })) }
    }

    fun importFrom(uri: Uri) {
        scope.launch {
            AppearanceStore.read(context, uri)
                .onSuccess { importing = it }
                .onFailure { toast(it.message ?: "Could not read the file") }
        }
    }

    fun confirmImport(applyNow: Boolean) {
        val found = importing ?: return
        importing = null
        scope.launch {
            val created = Profile(newId(), found.name, found.base, found.values, System.currentTimeMillis())
            persist(profiles.copy(profiles = profiles.profiles + created))
            if (applyNow) applyProfile(created) else toast(context.getString(R.string.p12_profile_added))
        }
    }
}

// settings > appearance studio: presets, every look setting by group, undo and redo, and saved profiles, all on top of the settings the app already has
@Composable
fun AppearanceStudioScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { StudioState(context.applicationContext, scope) }
    val prefs by context.dataStore.data.collectAsState(initial = null)
    val current = remember(prefs) { prefs?.let { AppearanceStore.snapshot(it) } }

    LaunchedEffect(Unit) { state.start() }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) state.exportTo(uri)
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) state.importFrom(uri)
    }

    // the gallery or the file manager, then the editor
    var wallpaperSourcesOpen by remember { mutableStateOf(false) }
    val wallpaperSources = rememberWallpaperSourceActions { uri ->
        state.setWallpaper(uri) { saved ->
            if (saved) navController.navigate(WallpaperEditorRoute)
        }
    }
    if (wallpaperSourcesOpen) {
        WallpaperSourceSheet(wallpaperSources, onDismiss = { wallpaperSourcesOpen = false })
    }

    SubSettingsScaffold(title = stringResource(R.string.p12_appearance_studio), onBack = { navController.navigateUp() }) {
        val values = current
        if (values == null) {
            Spacer(Modifier.height(24.dp))
            return@SubSettingsScaffold
        }
        val dirty = state.backup != null && state.backup != values
        val level = state.level
        val activeName = state.profiles.profiles.firstOrNull { it.id == state.profiles.active }?.name ?: "none yet"

        SettingsSection(null, controlItems(state, dirty, activeName))
        ReadabilityStudioSection()
        // F7: the widget's look — live preview, styles, presets, advanced knobs
        WidgetLookSection()
        SettingsSection("Looks", AppearancePresets.looks.map { presetItem(it, state) })
        SettingsSection("Performance", AppearancePresets.performance.map { presetItem(it, state) })

        val shown = AppearanceTokens.all.filter { level != StudioLevel.Basic || it.basic }
        StudioGroup.entries.forEach { group ->
            val inGroup = shown.filter { it.group == group }
            if (inGroup.isEmpty()) return@forEach
            val wallpaperItems = if (group == StudioGroup.Background) {
                listOf(
                    SettingsItem(
                        title = { Text(stringResource(R.string.p12_studio_choose_wallpaper)) },
                        descriptionText = "Used when App background is Wallpaper. The picture stays on this phone and is not part of profiles or exported files",
                        icon = painterResource(R.drawable.palette),
                        iconShape = CircleShape,
                        highlightKey = "Choose wallpaper",
                        searchText = "Choose wallpaper picture background",
                        onClick = { wallpaperSourcesOpen = true },
                    ),
                    SettingsItem(
                        title = { Text(stringResource(R.string.p12_studio_remove_wallpaper)) },
                        icon = painterResource(R.drawable.restore),
                        iconShape = CircleShape,
                        highlightKey = "Remove wallpaper",
                        searchText = "Remove wallpaper picture",
                        onClick = { state.removeWallpaper() },
                    ),
                )
            } else {
                emptyList<SettingsItem>()
            }
            val items = inGroup.map { tokenItem(it, state, values, level) } + wallpaperItems + if (level == StudioLevel.Basic) {
                emptyList<SettingsItem>()
            } else {
                listOf(
                    SettingsItem(
                        title = { Text(stringResource(R.string.p12_studio_reset_group, group.label)) },
                        descriptionText = "Back to the app's own values, one step in Undo",
                        icon = painterResource(R.drawable.restore),
                        iconShape = CircleShape,
                        highlightKey = "Reset ${group.label}",
                        searchText = "Reset ${group.label}",
                        onClick = { state.batch(inGroup.associate { it.id to AppearanceTokens.default(it) }) },
                    ),
                )
            }
            SettingsSection(group.label, items)
        }

        SettingsSection("Profiles", profileItems(state, level) { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) })
        Spacer(Modifier.height(140.dp))
    }

    state.menuFor?.let { profile ->
        AlertDialog(
            onDismissRequest = { state.menuFor = null },
            title = { Text(profile.name) },
            text = {
                Column {
                    TextButton(onClick = { state.menuFor = null; state.applyProfile(profile) }) { Text(stringResource(R.string.p12_studio_apply)) }
                    TextButton(onClick = { state.menuFor = null; state.naming = Naming(NameKind.Duplicate, profile) }) { Text(stringResource(R.string.p12_studio_duplicate)) }
                    TextButton(onClick = { state.menuFor = null; state.naming = Naming(NameKind.Rename, profile) }) { Text(stringResource(R.string.p12_studio_rename)) }
                    TextButton(onClick = {
                        state.menuFor = null
                        state.exportTarget = profile
                        exportPicker.launch("mochy-appearance.json")
                    }) { Text(stringResource(R.string.p12_studio_export_file)) }
                    TextButton(onClick = { state.menuFor = null; state.delete(profile) }) { Text(stringResource(R.string.p12_studio_delete)) }
                }
            },
            confirmButton = { TextButton(onClick = { state.menuFor = null }) { Text(stringResource(R.string.p12_studio_close)) } },
        )
    }

    state.naming?.let { naming ->
        var text by remember(naming) {
            mutableStateOf(
                when (naming.kind) {
                    NameKind.New -> "My look"
                    NameKind.Rename -> naming.profile?.name.orEmpty()
                    NameKind.Duplicate -> naming.profile?.name.orEmpty() + " copy"
                },
            )
        }
        AlertDialog(
            onDismissRequest = { state.naming = null },
            title = { Text(stringResource(R.string.p12_studio_profile_name)) },
            text = { OutlinedTextField(value = text, onValueChange = { text = it.take(60) }, singleLine = true) },
            confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { state.confirmName(naming, text.trim()) }) { Text(stringResource(R.string.p12_studio_save)) } },
            dismissButton = { TextButton(onClick = { state.naming = null }) { Text(stringResource(R.string.p12_studio_cancel)) } },
        )
    }

    state.importing?.let { found ->
        AlertDialog(
            onDismissRequest = { state.importing = null },
            title = { Text(found.name) },
            text = {
                Text(
                    "${found.values.size} settings can be used" +
                        (if (found.ignored > 0) ", ${found.ignored} were left out because this version does not know them or they are out of range." else ".") +
                        " Nothing is applied until you choose.",
                )
            },
            confirmButton = { TextButton(onClick = { state.confirmImport(true) }) { Text(stringResource(R.string.p12_studio_add_apply)) } },
            dismissButton = {
                Row {
                    TextButton(onClick = { state.confirmImport(false) }) { Text(stringResource(R.string.p12_studio_add_only)) }
                    TextButton(onClick = { state.importing = null }) { Text(stringResource(R.string.p12_studio_cancel)) }
                }
            },
        )
    }

    // nothing is left half applied any more, so the dialog that asked about it is gone
}

@Composable
private fun controlItems(state: StudioState, dirty: Boolean, activeName: String): List<SettingsItem> = listOf(
    SettingsItem(
        title = { Text(if (dirty) "Unapplied changes" else "Your look") },
        descriptionText = "Profile: $activeName. Changes show across the app right away.",
        icon = painterResource(R.drawable.palette),
        iconShape = CircleShape,
        highlightKey = "Appearance Studio",
        searchText = "Appearance Studio",
        trailingContent = null,
    ),
    SettingsItem(
        title = { Text(stringResource(R.string.p12_studio_steps)) },
        highlightKey = "Appearance Studio steps",
        searchText = "Undo redo apply discard",
        description = {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(enabled = state.undoStack.isNotEmpty(), onClick = { state.undo() }) { Text(stringResource(R.string.p12_studio_undo)) }
                TextButton(enabled = state.redoStack.isNotEmpty(), onClick = { state.redo() }) { Text(stringResource(R.string.p12_studio_redo)) }
                TextButton(
                    enabled = true,
                    onClick = { state.batch(AppearanceTokens.all.associate { it.id to AppearanceTokens.default(it) }) },
                ) { Text(stringResource(R.string.p12_studio_reset_mochy)) }
            }
        },
    ),
    SettingsItem(
        title = { Text(stringResource(R.string.p12_studio_detail)) },
        highlightKey = "Appearance Studio level",
        searchText = "Basic Advanced Expert",
        description = {
            Pills(StudioLevel.entries.map { it.name to it.label }, state.level.name) { state.level = StudioLevel.valueOf(it) }
        },
    ),
)

@Composable
internal fun presetItem(preset: Preset, state: StudioState): SettingsItem = SettingsItem(
    title = { Text(preset.name) },
    descriptionText = preset.description,
    icon = painterResource(R.drawable.palette),
    iconShape = CircleShape,
    highlightKey = preset.name,
    searchText = preset.name,
    onClick = { state.applyPreset(preset) },
)

@Composable
internal fun profileItems(state: StudioState, level: StudioLevel, pickImport: () -> Unit): List<SettingsItem> = buildList {
    state.profiles.profiles.forEach { profile ->
        add(
            SettingsItem(
                title = { Text(profile.name) },
                descriptionText = (if (profile.id == state.profiles.active) "Active · " else "") + "${profile.values.size} settings",
                icon = painterResource(R.drawable.palette),
                iconShape = CircleShape,
                highlightKey = "Profile ${profile.name}",
                searchText = profile.name,
                onClick = { state.menuFor = profile },
            ),
        )
    }
    add(
        SettingsItem(
            title = { Text(stringResource(R.string.p12_studio_save_profile)) },
            icon = painterResource(R.drawable.palette),
            iconShape = CircleShape,
            highlightKey = "Save look as profile",
            searchText = "Save look as profile",
            onClick = { state.naming = Naming(NameKind.New, null) },
        ),
    )
    add(
        SettingsItem(
            title = { Text(stringResource(R.string.p12_studio_import_profile)) },
            descriptionText = "Only look settings are read, nothing in the file is ever run",
            icon = painterResource(R.drawable.palette),
            iconShape = CircleShape,
            highlightKey = "Import appearance profile",
            searchText = "Import appearance profile",
            onClick = pickImport,
        ),
    )
    if (level != StudioLevel.Basic) {
        add(
            SettingsItem(
                title = { Text(stringResource(R.string.p12_studio_reset_all)) },
                descriptionText = "Back to the app's own values, one step in Undo",
                icon = painterResource(R.drawable.restore),
                iconShape = CircleShape,
                highlightKey = "Reset appearance",
                searchText = "Reset appearance",
                onClick = { state.resetAll() },
            ),
        )
    }
}

@Composable
internal fun tokenItem(token: Token, state: StudioState, values: Map<String, String>, level: StudioLevel): SettingsItem {
    val value = values[token.id] ?: AppearanceTokens.default(token)
    val title = AppearanceTokens.title(token)
    val detail = if (level == StudioLevel.Expert) "${token.id}  ·  ${AppearanceTokens.range(token)}" else AppearanceTokens.description(token)
    val icon = painterResource(tokenIconRes(token.id))
    val hint = Color.White.copy(alpha = 0.6f)
    return when (token) {
        is SpecToken -> when (val spec = token.spec) {
            is SafeAppSettings.Toggle -> switchItem(
                key = title,
                title = title,
                icon = icon,
                checked = value == "true",
                onCheckedChange = { state.change(token, it.toString()) },
                description = detail,
            )
            is SafeAppSettings.Slider -> SettingsItem(
                title = { Text(title) },
                icon = icon,
                iconShape = CircleShape,
                highlightKey = title,
                searchText = title,
                description = {
                    var shown by remember(value) { mutableStateOf(value.toFloatOrNull() ?: spec.default) }
                    Column {
                        Text(
                            "${formatNumber(shown)}${if (spec.unit.isNotEmpty()) " " + spec.unit else ""}  ·  $detail",
                            color = hint,
                            fontSize = 12.sp,
                        )
                        DefaultPlayerSeekBarSlider(
                            value = shown,
                            onValueChange = {
                                shown = it
                                state.change(token, it.toString(), 150L)
                            },
                            valueRange = spec.min..spec.max,
                            steps = stepsOf(spec),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                },
            )
            is SafeAppSettings.Choice -> SettingsItem(
                title = { Text(title) },
                icon = icon,
                iconShape = CircleShape,
                highlightKey = title,
                searchText = title,
                description = {
                    Column {
                        Text(detail, color = hint, fontSize = 12.sp)
                        Pills(spec.options, value) { state.change(token, it) }
                    }
                },
            )
            else -> SettingsItem(title = { Text(title) }, icon = icon, iconShape = CircleShape)
        }
        DarkModeToken -> SettingsItem(
            title = { Text(title) },
            icon = icon,
            iconShape = CircleShape,
            highlightKey = title,
            searchText = title,
            description = {
                Column {
                    Text(detail, color = hint, fontSize = 12.sp)
                    Pills(listOf("AUTO" to "System", "ON" to "Dark", "OFF" to "Light"), value) { state.change(token, it) }
                }
            },
        )
        is ExtraToken -> extraItem(token, state, value, detail)
        AccentToken -> SettingsItem(
            title = { Text(title) },
            icon = icon,
            iconShape = CircleShape,
            highlightKey = title,
            searchText = title,
            description = {
                Column {
                    Text(detail, color = hint, fontSize = 12.sp)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppearanceTokens.accentChoices.forEach { argb ->
                            val selected = value == argb.toString()
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(Color(argb))
                                    .border(2.dp, if (selected) Color.White else Color.Transparent, androidx.compose.foundation.shape.CircleShape)
                                    .clickable { state.change(token, argb.toString()) },
                            )
                        }
                    }
                }
            },
        )
    }
}

private val ColorChoices: List<Int> = listOf(
    0xFF000000.toInt(), 0xFF0A0F1E.toInt(), 0xFF08120C.toInt(), 0xFF14080C.toInt(), 0xFF1A1A1A.toInt(), 0xFF2B2B2B.toInt(),
    0xFF8E8E8E.toInt(), 0xFFEDEDED.toInt(), 0xFFFFFFFF.toInt(), 0xFF8B80F9.toInt(), 0xFF4C8DFF.toInt(), 0xFF2BC4B0.toInt(),
    0xFF5FD068.toInt(), 0xFFF2C94C.toInt(), 0xFFF2994A.toInt(), 0xFFEB5757.toInt(), 0xFFF06292.toInt(),
)

// the studio's own settings: a number on a slider, one of a few choices, or a color from swatches or a hex code
@Composable
private fun extraItem(token: ExtraToken, state: StudioState, value: String, detail: String): SettingsItem {
    val icon = painterResource(tokenIconRes(token.id))
    val hint = Color.White.copy(alpha = 0.6f)
    val title = token.title
    return when (token) {
        is NumberExtra -> SettingsItem(
            title = { Text(title) },
            icon = icon,
            iconShape = CircleShape,
            highlightKey = title,
            searchText = title,
            description = {
                var shown by remember(value) { mutableStateOf(value.toFloatOrNull() ?: token.fallback) }
                val steps = (((token.max - token.min) / token.step).roundToInt() - 1).coerceAtLeast(0)
                Column {
                    Text(
                        "${formatNumber(shown)}${if (token.unit.isNotEmpty()) " " + token.unit else ""}  ·  $detail",
                        color = hint,
                        fontSize = 12.sp,
                    )
                    DefaultPlayerSeekBarSlider(
                        value = shown,
                        onValueChange = {
                            shown = it
                            state.change(token, it.toString(), 150L)
                        },
                        valueRange = token.min..token.max,
                        steps = steps,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
        )
        is ChoiceExtra -> SettingsItem(
            title = { Text(title) },
            icon = icon,
            iconShape = CircleShape,
            highlightKey = title,
            searchText = title,
            description = {
                Column {
                    Text(detail, color = hint, fontSize = 12.sp)
                    Pills(token.options, value) { state.change(token, it) }
                }
            },
        )
        is ColorExtra -> SettingsItem(
            title = { Text(title) },
            icon = icon,
            iconShape = CircleShape,
            highlightKey = title,
            searchText = title,
            description = {
                val current = value.toIntOrNull() ?: token.fallback
                var hex by remember(value) { mutableStateOf(String.format("#%06X", current and 0xFFFFFF)) }
                Column {
                    Text(detail, color = hint, fontSize = 12.sp)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ColorChoices.forEach { argb ->
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        2.dp,
                                        if (argb == current) Color.White else Color.White.copy(alpha = 0.18f),
                                        androidx.compose.foundation.shape.CircleShape,
                                    )
                                    .clickable { state.change(token, argb.toString()) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = hex,
                        onValueChange = { text ->
                            hex = text.take(9)
                            if (parseColorValue(text) != null) state.change(token, text)
                        },
                        singleLine = true,
                        label = { Text(stringResource(R.string.p12_studio_hex_hint)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            },
        )
    }
}

internal fun stepsOf(spec: SafeAppSettings.Slider): Int {
    val step = spec.step ?: return 0
    return (((spec.max - spec.min) / step).roundToInt() - 1).coerceAtLeast(0)
}

internal fun formatNumber(value: Float): String = if (value % 1f == 0f) value.toInt().toString() else String.format("%.1f", value)

// a row of choices, the picked one outlined
@Composable
internal fun Pills(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            Text(
                label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (on) 0.22f else 0.08f))
                    .border(1.dp, if (on) Color.White.copy(alpha = 0.8f) else Color.Transparent, RoundedCornerShape(14.dp))
                    .clickable { onPick(value) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}
