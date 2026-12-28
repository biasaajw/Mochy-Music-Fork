// WidgetLook.kt
// F7 — the widget's look: styles (Polos/Kaca/Warna), ready presets (Malam, Siang, Embun,
// Kristal, Senja) and the advanced knobs (Warna & cahaya, Kapsul, Kartu, Sampul).
// The colour maths lives here as pure functions so unit tests can check it without android graphics.

package com.mochyy.mochymusic.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.flow.first

/** the widgets the settings can preview */
enum class WidgetPreviewKind { NP_4X2, NP_2X2, NP_4X1, CLASSIC_LARGE, CLASSIC_WIDE, CLASSIC_SQUARE, TURNTABLE }

/** how the widget's background is made */
enum class WidgetLookStyle {
    /** Polos: a flat colour — Hitam or the theme's own (Otomatis) */
    PLAIN,
    /** Kaca: the cover behind frosted (Buram) or nearly clear (Bening) */
    GLASS,
    /** Warna: the cover's colour (Sampul) or a fixed gradient (Gradasi) */
    COLOR,
}

/** the ready-made looks */
enum class WidgetLookPreset {
    MALAM, SIANG, EMBUN, KRISTAL, SENJA,
}

/** the whole look, as the settings screen writes it and the widget manager reads it */
data class WidgetLookConfig(
    val style: WidgetLookStyle = WidgetLookStyle.GLASS,
    val preset: WidgetLookPreset = WidgetLookPreset.MALAM,
    /** Warna: Sampul (true) or Gradasi (false) */
    val useCoverColor: Boolean = true,
    /** Kaca: Bening (true) or Buram (false) */
    val glassClear: Boolean = false,
    /** Polos: Hitam (true) or Otomatis, the theme's own (false) */
    val plainBlack: Boolean = true,
    /** Atur lanjut: how much light the look carries, where 50 is untouched */
    val lightness: Int = 50,
    /** content: the lyric lines on the lyric widgets */
    val lyric: Boolean = true,
    /** content: the upcoming lyric line under the current one */
    val nextLine: Boolean = true,
    /** content: progress bar and times */
    val progress: Boolean = true,
    /** content: the like button */
    val like: Boolean = true,
    /** 0 small, 1 normal, 2 large */
    val textSize: Int = 1,
    /** Atur lanjut: show the cover art */
    val cover: Boolean = true,
) {
    companion object {
        val DEFAULT = WidgetLookConfig()
    }
}

// one key per knob, so the settings screen can change one without touching the others
val WidgetStyleKey = stringPreferencesKey("widgetLookStyle")
val WidgetPresetKey = stringPreferencesKey("widgetLookPreset")
val WidgetUseCoverColorKey = booleanPreferencesKey("widgetLookUseCoverColor")
val WidgetGlassClearKey = booleanPreferencesKey("widgetLookGlassClear")
val WidgetPlainBlackKey = booleanPreferencesKey("widgetLookPlainBlack")
val WidgetLightnessKey = intPreferencesKey("widgetLookLightness")
val WidgetLyricKey = booleanPreferencesKey("widgetLookLyric")
val WidgetNextLineKey = booleanPreferencesKey("widgetLookNextLine")
val WidgetProgressKey = booleanPreferencesKey("widgetLookProgress")
val WidgetLikeKey = booleanPreferencesKey("widgetLookLike")
val WidgetTextSizeKey = intPreferencesKey("widgetLookTextSize")
val WidgetCoverKey = booleanPreferencesKey("widgetLookCover")

// reads and writes the look in DataStore, shared by the settings screen and the widget manager
object WidgetLookStore {
    /** the look from a snapshot the caller already holds, defaults when a knob was never written */
    fun lookSync(prefs: Preferences): WidgetLookConfig = WidgetLookConfig(
        style = prefs[WidgetStyleKey]?.toEnum() ?: WidgetLookStyle.GLASS,
        preset = prefs[WidgetPresetKey]?.toEnum() ?: WidgetLookPreset.MALAM,
        useCoverColor = prefs[WidgetUseCoverColorKey] ?: true,
        glassClear = prefs[WidgetGlassClearKey] ?: false,
        plainBlack = prefs[WidgetPlainBlackKey] ?: true,
        lightness = prefs[WidgetLightnessKey] ?: 50,
        lyric = prefs[WidgetLyricKey] ?: true,
        nextLine = prefs[WidgetNextLineKey] ?: true,
        progress = prefs[WidgetProgressKey] ?: true,
        like = prefs[WidgetLikeKey] ?: true,
        textSize = prefs[WidgetTextSizeKey] ?: 1,
        cover = prefs[WidgetCoverKey] ?: true,
    )

    suspend fun look(context: Context): WidgetLookConfig =
        lookSync(context.dataStore.data.first())

    suspend fun save(context: Context, config: WidgetLookConfig) {
        context.dataStore.edit { prefs ->
            prefs[WidgetStyleKey] = config.style.name
            prefs[WidgetPresetKey] = config.preset.name
            prefs[WidgetUseCoverColorKey] = config.useCoverColor
            prefs[WidgetGlassClearKey] = config.glassClear
            prefs[WidgetPlainBlackKey] = config.plainBlack
            prefs[WidgetLightnessKey] = config.lightness
            prefs[WidgetLyricKey] = config.lyric
            prefs[WidgetNextLineKey] = config.nextLine
            prefs[WidgetProgressKey] = config.progress
            prefs[WidgetLikeKey] = config.like
            prefs[WidgetTextSizeKey] = config.textSize
            prefs[WidgetCoverKey] = config.cover
        }
    }

    private inline fun <reified T : Enum<T>> String.toEnum(): T? =
        enumValues<T>().firstOrNull { it.name == this }
}

/** each preset's own gradient, dark at the bottom and a shade lighter at the top */
data class PresetColors(val bottom: Long, val top: Long, val isNight: Boolean)

internal fun presetColors(preset: WidgetLookPreset): PresetColors = when (preset) {
    WidgetLookPreset.MALAM -> PresetColors(0xFF0A0A1A, 0xFF1A1A2E, isNight = true)
    WidgetLookPreset.SIANG -> PresetColors(0xFFE8E6E0, 0xFFF7F5EF, isNight = false)
    WidgetLookPreset.EMBUN -> PresetColors(0xFF16241E, 0xFF2A4438, isNight = true)
    WidgetLookPreset.KRISTAL -> PresetColors(0xFF101826, 0xFF2A3C54, isNight = true)
    WidgetLookPreset.SENJA -> PresetColors(0xFF2A1420, 0xFF54263A, isNight = true)
}

/** shifts a colour's brightness by [lightness] (-100..100, 0 untouched), keeping its hue — "Warna & cahaya" */
internal fun applyLightness(color: Int, lightness: Int): Int {
    if (lightness == 0) return color
    val shift = lightness.coerceIn(-100, 100) * 255 / 100
    val a = color ushr 24
    fun channel(v: Int) = (v + shift).coerceIn(0, 255)
    val r = channel(color shr 16 and 0xFF)
    val g = channel(color shr 8 and 0xFF)
    val b = channel(color and 0xFF)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

/** the widget's flat background colour for the PLAIN style — Hitam, or the theme's own surface */
internal fun plainBackground(plainBlack: Boolean, isNightTheme: Boolean): Int {
    return if (plainBlack) 0xFF060606.toInt() else if (isNightTheme) 0xFF141414.toInt() else 0xFFF2F2F2.toInt()
}

/**
 * the widget's background colour for the COLOR style — the cover's accent is used as it comes
 * (the caller has already applied the look's lightness to it), the preset's gradient mid-point
 * gets the lightness applied here since it has no caller of its own
 */
internal fun colorBackground(config: WidgetLookConfig, coverAccent: Int?): Int {
    if (config.useCoverColor && coverAccent != null) return coverAccent
    val colors = presetColors(config.preset)
    // a plain mix of the gradient's two ends, so a single colour can stand in for it
    val a = colors.bottom and 0xFFFFFFFF
    val b = colors.top and 0xFFFFFFFF
    val mix = { shift: Int -> (((a shr shift and 0xFF) + (b shr shift and 0xFF)) / 2).toInt() }
    val mixed = (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    return applyLightness(mixed, config.lightness - 50)
}

/** how far the frosted backdrop blurs for the GLASS style — Bening keeps much more of the cover */
internal fun glassBlurRadius(glassClear: Boolean): Int = if (glassClear) 2 else 8
