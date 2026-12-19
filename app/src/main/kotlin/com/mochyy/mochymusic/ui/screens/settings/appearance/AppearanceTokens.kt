// AppearanceTokens.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.mochyy.mochymusic.constants.DarkModeKey
import com.mochyy.mochymusic.constants.SelectedThemeColorKey
import com.mochyy.mochymusic.modules.security.SafeAppSettings
import com.mochyy.mochymusic.ui.screens.DarkMode
import com.mochyy.mochymusic.ui.theme.DefaultThemeColor
import kotlin.math.roundToInt

// how much of the look is shown: basic is a handful of switches, advanced every setting, expert adds the raw ids, ranges and file transfer
internal enum class StudioLevel(val label: String) { Basic("Basic"), Advanced("Advanced"), Expert("Expert") }

internal enum class StudioGroup(val label: String) {
    ThemeColors("Theme & colors"),
    Background("Background & panels"),
    Typography("Text & size"),
    Player("Player & layout"),
    Shapes("Shapes & components"),
    Effects("Effects & animation"),
    Lyrics("Lyrics"),
    Interaction("Gestures & interaction"),
}

/**
 * One thing the studio can change. Nothing here keeps its own value: each token reads and writes the preference mochy's own
 * settings already use, so every screen of the app keeps working from the same place and the studio is only another way in.
 */
internal sealed interface Token {
    val id: String
    val group: StudioGroup
    val basic: Boolean
}

// a setting from the app's validated settings list (the same one look modules are limited to), with its range and options
internal class SpecToken(val spec: SafeAppSettings.Spec, override val group: StudioGroup, override val basic: Boolean) : Token {
    override val id: String get() = spec.id
}

internal object DarkModeToken : Token {
    override val id = "darkmode"
    override val group = StudioGroup.ThemeColors
    override val basic = true
}

internal object AccentToken : Token {
    override val id = "accent"
    override val group = StudioGroup.ThemeColors
    override val basic = true
}

internal object AppearanceTokens {
    // id, group, shown in basic; an id the settings list no longer has is skipped, so a renamed setting never breaks the page
    private val layout: List<Triple<String, StudioGroup, Boolean>> = listOf(
        Triple("dynamictheme", StudioGroup.ThemeColors, true),
        Triple("pureblack", StudioGroup.ThemeColors, true),
        Triple("playerstyle", StudioGroup.Player, true),
        Triple("homestyle", StudioGroup.Player, false),
        Triple("playliststyle", StudioGroup.Player, false),
        Triple("playerbackground", StudioGroup.Player, false),
        Triple("flagshipbackground", StudioGroup.Player, false),
        Triple("slimnavbar", StudioGroup.Player, false),
        Triple("playerstatusbar", StudioGroup.Player, false),
        Triple("playernavbar", StudioGroup.Player, false),
        Triple("coverrounding", StudioGroup.Shapes, true),
        Triple("bottombar", StudioGroup.Shapes, false),
        Triple("blur", StudioGroup.Effects, true),
        Triple("progressiveblur", StudioGroup.Effects, false),
        Triple("blurquality", StudioGroup.Effects, false),
        Triple("blurstrength", StudioGroup.Effects, false),
        Triple("elementblur", StudioGroup.Effects, false),
        Triple("animations", StudioGroup.Effects, true),
        Triple("animationspeed", StudioGroup.Effects, true),
        Triple("highrefreshrate", StudioGroup.Effects, false),
        Triple("lyricsmotion", StudioGroup.Lyrics, false),
        Triple("lyricsbloom", StudioGroup.Lyrics, false),
        Triple("lyricssoftlight", StudioGroup.Lyrics, false),
        Triple("lyricsglow", StudioGroup.Lyrics, false),
        Triple("lyricstextsize", StudioGroup.Lyrics, false),
        Triple("lyricslinespacing", StudioGroup.Lyrics, false),
        Triple("floatinglyrics", StudioGroup.Lyrics, false),
        Triple("swipedownanywhere", StudioGroup.Interaction, false),
        Triple("swipeupfollows", StudioGroup.Interaction, false),
    )

    val all: List<Token> by lazy {
        listOf<Token>(DarkModeToken, AccentToken) + AppearanceExtras.all + layout.mapNotNull { (id, group, basic) ->
            SafeAppSettings.find(id)?.let { SpecToken(it, group, basic) }
        }
    }

    val byId: Map<String, Token> by lazy { all.associateBy { it.id } }

    val accentChoices: List<Int> = listOf(
        0xFF8E8E8E.toInt(), 0xFF8B80F9.toInt(), 0xFF4C8DFF.toInt(), 0xFF2BC4B0.toInt(), 0xFF5FD068.toInt(),
        0xFFF2C94C.toInt(), 0xFFF2994A.toInt(), 0xFFEB5757.toInt(), 0xFFF06292.toInt(), 0xFFEDEDED.toInt(),
    )

    fun title(token: Token): String = when (token) {
        is SpecToken -> token.spec.title
        DarkModeToken -> "Dark mode"
        AccentToken -> "Accent color"
        is ExtraToken -> token.title
    }

    fun description(token: Token): String = when (token) {
        is SpecToken -> token.spec.description
        DarkModeToken -> "Follow the phone, or stay dark or light"
        AccentToken -> "The app's main color while Dynamic theme is off"
        is ExtraToken -> token.description
    }

    // what a value can be, for the expert view
    fun range(token: Token): String = when (token) {
        is SpecToken -> when (val spec = token.spec) {
            is SafeAppSettings.Toggle -> "on / off"
            is SafeAppSettings.Slider -> "${spec.min} to ${spec.max}${if (spec.unit.isNotEmpty()) " ${spec.unit}" else ""}"
            is SafeAppSettings.Choice -> spec.options.joinToString(" / ") { it.first }
            else -> ""
        }
        DarkModeToken -> "AUTO / ON / OFF"
        AccentToken -> "any ARGB color"
        is ExtraToken -> token.range()
    }

    fun default(token: Token): String = when (token) {
        is SpecToken -> when (val spec = token.spec) {
            is SafeAppSettings.Toggle -> (if (spec.inverted) !spec.default else spec.default).toString()
            is SafeAppSettings.Slider -> spec.default.toString()
            is SafeAppSettings.Choice -> spec.default
            else -> ""
        }
        DarkModeToken -> DarkMode.AUTO.name
        AccentToken -> DefaultThemeColor.toArgb().toString()
        is ExtraToken -> token.fallbackValue()
    }

    /** the value as the user sees it (a toggle that is stored the other way round already turned back) */
    fun read(prefs: Preferences, token: Token): String = when (token) {
        is SpecToken -> when (val spec = token.spec) {
            is SafeAppSettings.Toggle -> {
                val stored = prefs[spec.key] ?: spec.default
                (if (spec.inverted) !stored else stored).toString()
            }
            is SafeAppSettings.Slider -> (prefs[spec.key] ?: spec.default).toString()
            is SafeAppSettings.Choice -> prefs[spec.key] ?: spec.default
            else -> ""
        }
        DarkModeToken -> prefs[DarkModeKey]?.takeIf { value -> DarkMode.entries.any { it.name == value } } ?: DarkMode.AUTO.name
        AccentToken -> (prefs[SelectedThemeColorKey] ?: DefaultThemeColor.toArgb()).toString()
        is ExtraToken -> token.read(prefs)
    }

    /** a value cleaned up to what the token takes, or null when it is not something the token can be (out of range, unknown option, not a number) */
    fun normalise(token: Token, raw: String): String? = when (token) {
        is SpecToken -> when (val spec = token.spec) {
            is SafeAppSettings.Toggle -> raw.trim().lowercase().toBooleanStrictOrNull()?.toString()
            is SafeAppSettings.Slider -> raw.trim().toFloatOrNull()?.takeIf { it.isFinite() }?.let { snap(it, spec) }?.toString()
            is SafeAppSettings.Choice -> raw.trim().takeIf { value -> spec.options.any { it.first == value } }
            else -> null
        }
        DarkModeToken -> raw.trim().uppercase().takeIf { value -> DarkMode.entries.any { it.name == value } }
        AccentToken -> raw.trim().toIntOrNull()?.toString()
        is ExtraToken -> token.normalise(raw)
    }

    // inside the range and on the slider's own steps, rounded so 0.7 does not come back as 0.70000005
    private fun snap(value: Float, spec: SafeAppSettings.Slider): Float {
        val clamped = value.coerceIn(spec.min, spec.max)
        val step = spec.step ?: return clamped
        val snapped = (spec.min + ((clamped - spec.min) / step).roundToInt() * step).coerceIn(spec.min, spec.max)
        return (snapped * 1000f).roundToInt() / 1000f
    }

    /** writes an already normalised value into the preferences, false when the token cannot take it */
    fun write(prefs: MutablePreferences, token: Token, value: String): Boolean {
        when (token) {
            is SpecToken -> when (val spec = token.spec) {
                is SafeAppSettings.Toggle -> {
                    val shown = value.toBooleanStrictOrNull() ?: return false
                    prefs[spec.key] = if (spec.inverted) !shown else shown
                }
                is SafeAppSettings.Slider -> prefs[spec.key] = value.toFloatOrNull() ?: return false
                is SafeAppSettings.Choice -> prefs[spec.key] = value
                else -> return false
            }
            DarkModeToken -> prefs[DarkModeKey] = value
            AccentToken -> prefs[SelectedThemeColorKey] = value.toIntOrNull() ?: return false
            is ExtraToken -> if (!token.write(prefs, value)) return false
        }
        return true
    }
}
