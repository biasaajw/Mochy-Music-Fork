// AppearanceExtras.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.mochyy.mochymusic.constants.BackgroundColorAKey
import com.mochyy.mochymusic.constants.BackgroundColorBKey
import com.mochyy.mochymusic.constants.BackgroundDimKey
import com.mochyy.mochymusic.constants.BackgroundDirectionKey
import com.mochyy.mochymusic.constants.BackgroundModeKey
import com.mochyy.mochymusic.constants.CornerScaleKey
import com.mochyy.mochymusic.constants.PaletteAccentKey
import com.mochyy.mochymusic.constants.PaletteBackgroundKey
import com.mochyy.mochymusic.constants.PaletteDefaults
import com.mochyy.mochymusic.constants.PaletteModeKey
import com.mochyy.mochymusic.constants.PalettePanelKey
import com.mochyy.mochymusic.constants.PaletteSecondaryKey
import com.mochyy.mochymusic.constants.PaletteTextKey
import com.mochyy.mochymusic.constants.PanelOpacityKey
import com.mochyy.mochymusic.constants.TextScaleKey
import com.mochyy.mochymusic.constants.UiScaleKey
import kotlin.math.roundToInt

/**
 * Look settings that did not exist before the studio. MochyTheme reads them, so they take effect on every screen, and as
 * tokens they get presets, profiles, undo and file transfer like the rest.
 */
internal sealed class ExtraToken(
    override val id: String,
    override val group: StudioGroup,
    override val basic: Boolean,
    val title: String,
    val description: String,
) : Token {
    abstract fun fallbackValue(): String
    abstract fun read(prefs: Preferences): String
    abstract fun normalise(raw: String): String?
    abstract fun write(prefs: MutablePreferences, value: String): Boolean
    abstract fun range(): String
}

internal class ChoiceExtra(
    id: String, group: StudioGroup, basic: Boolean, title: String, description: String,
    val key: Preferences.Key<String>,
    val fallback: String,
    val options: List<Pair<String, String>>,
) : ExtraToken(id, group, basic, title, description) {
    override fun fallbackValue() = fallback
    override fun read(prefs: Preferences) = prefs[key]?.takeIf { value -> options.any { it.first == value } } ?: fallback
    override fun normalise(raw: String) = raw.trim().takeIf { value -> options.any { it.first == value } }
    override fun write(prefs: MutablePreferences, value: String): Boolean {
        prefs[key] = value
        return true
    }
    override fun range() = options.joinToString(" / ") { it.first }
}

internal class NumberExtra(
    id: String, group: StudioGroup, basic: Boolean, title: String, description: String,
    val key: Preferences.Key<Float>,
    val fallback: Float,
    val min: Float,
    val max: Float,
    val step: Float,
    val unit: String,
) : ExtraToken(id, group, basic, title, description) {
    private fun snap(value: Float): Float {
        val clamped = value.coerceIn(min, max)
        val snapped = (min + ((clamped - min) / step).roundToInt() * step).coerceIn(min, max)
        return (snapped * 1000f).roundToInt() / 1000f
    }

    override fun fallbackValue() = fallback.toString()
    override fun read(prefs: Preferences) = snap(prefs[key] ?: fallback).toString()
    override fun normalise(raw: String) = raw.trim().toFloatOrNull()?.takeIf { it.isFinite() }?.let { snap(it) }?.toString()
    override fun write(prefs: MutablePreferences, value: String): Boolean {
        prefs[key] = value.toFloatOrNull() ?: return false
        return true
    }
    override fun range() = "$min to $max${if (unit.isNotEmpty()) " $unit" else ""}"
}

internal class ColorExtra(
    id: String, group: StudioGroup, basic: Boolean, title: String, description: String,
    val key: Preferences.Key<Int>,
    val fallback: Int,
) : ExtraToken(id, group, basic, title, description) {
    override fun fallbackValue() = fallback.toString()
    override fun read(prefs: Preferences) = (prefs[key] ?: fallback).toString()
    override fun normalise(raw: String) = parseColorValue(raw)?.toString()
    override fun write(prefs: MutablePreferences, value: String): Boolean {
        prefs[key] = value.toIntOrNull() ?: return false
        return true
    }
    override fun range() = "#RRGGBB"
}

/** a color as #RRGGBB, #AARRGGBB or a plain ARGB number; null for anything else */
internal fun parseColorValue(raw: String): Int? {
    val text = raw.trim()
    if (text.startsWith("#")) {
        val hex = text.drop(1)
        if (hex.length != 6 && hex.length != 8) return null
        val number = hex.toLongOrNull(16) ?: return null
        return if (hex.length == 6) (0xFF000000L or number).toInt() else number.toInt()
    }
    return text.toIntOrNull()
}

internal object AppearanceExtras {
    val all: List<ExtraToken> = listOf(
        ChoiceExtra(
            "palettemode", StudioGroup.ThemeColors, true, "Colors",
            "Mochy's own greys, the phone's Material You colors (Android 12 and up), or your own five colors below",
            PaletteModeKey, "DEFAULT",
            listOf("DEFAULT" to "Mochy", "SYSTEM" to "System", "CUSTOM" to "Custom"),
        ),
        ColorExtra("paletteaccent", StudioGroup.ThemeColors, false, "Custom: accent", "Buttons, sliders and highlights. Used when Colors is Custom", PaletteAccentKey, PaletteDefaults.accent),
        ColorExtra("palettesecondary", StudioGroup.ThemeColors, false, "Custom: secondary", "Second accent for chips and soft highlights. Used when Colors is Custom", PaletteSecondaryKey, PaletteDefaults.secondary),
        ColorExtra("palettebackground", StudioGroup.ThemeColors, false, "Custom: background", "The color behind every screen. Used when Colors is Custom", PaletteBackgroundKey, PaletteDefaults.background),
        ColorExtra("palettepanel", StudioGroup.ThemeColors, false, "Custom: cards and panels", "Cards, sheets and menus. Used when Colors is Custom", PalettePanelKey, PaletteDefaults.panel),
        ColorExtra("palettetext", StudioGroup.ThemeColors, false, "Custom: text", "Text and icons. Used when Colors is Custom", PaletteTextKey, PaletteDefaults.text),
        ChoiceExtra(
            "backgroundmode", StudioGroup.Background, true, "App background",
            "A gradient or your own picture behind every screen",
            BackgroundModeKey, "NONE",
            listOf("NONE" to "None", "GRADIENT" to "Gradient", "WALLPAPER" to "Wallpaper"),
        ),
        ColorExtra("bgcolora", StudioGroup.Background, false, "Gradient: first color", "Also the color shown before a wallpaper picture is chosen", BackgroundColorAKey, PaletteDefaults.gradientA),
        ColorExtra("bgcolorb", StudioGroup.Background, false, "Gradient: second color", "Where the gradient ends", BackgroundColorBKey, PaletteDefaults.gradientB),
        ChoiceExtra(
            "bgdirection", StudioGroup.Background, false, "Gradient direction", "Which way the two colors run",
            BackgroundDirectionKey, "DIAGONAL",
            listOf("VERTICAL" to "Top to bottom", "HORIZONTAL" to "Left to right", "DIAGONAL" to "Diagonal"),
        ),
        NumberExtra("bgdim", StudioGroup.Background, false, "Dim the background", "Darkens a picture or gradient so text stays easy to read", BackgroundDimKey, 0.3f, 0f, 0.8f, 0.05f, ""),
        NumberExtra("panelopacity", StudioGroup.Background, false, "Panel opacity", "How solid cards and panels are over the background: 0% shows the background fully, 100% is solid", PanelOpacityKey, 1f, 0f, 1f, 0.05f, ""),
        NumberExtra("textscale", StudioGroup.Typography, true, "Text size", "Makes all text bigger or smaller, like the phone's font size", TextScaleKey, 1f, 0.85f, 1.3f, 0.05f, "x"),
        NumberExtra("uiscale", StudioGroup.Typography, false, "Interface size", "Scales everything, spacing and buttons included, like the phone's display size", UiScaleKey, 1f, 0.85f, 1.15f, 0.05f, "x"),
        NumberExtra("cornerscale", StudioGroup.Shapes, true, "Corner roundness", "Rounds the cards, panels, buttons and sheets; covers have their own slider under Cover rounding", CornerScaleKey, 1f, 0f, 1f, 0.05f, "x"),
    )
}
