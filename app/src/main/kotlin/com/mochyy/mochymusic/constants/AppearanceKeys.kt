// AppearanceKeys.kt

package com.mochyy.mochymusic.constants

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

// the look settings added by the appearance studio; MochyTheme reads them, so they reach every screen from one place

// DEFAULT is mochy's own greys, SYSTEM the phone's Material You colors (Android 12 and up), CUSTOM the five colors below
val PaletteModeKey = stringPreferencesKey("paletteMode")
val PaletteAccentKey = intPreferencesKey("paletteAccent")
val PaletteSecondaryKey = intPreferencesKey("paletteSecondary")
val PaletteBackgroundKey = intPreferencesKey("paletteBackground")
val PalettePanelKey = intPreferencesKey("palettePanel")
val PaletteTextKey = intPreferencesKey("paletteText")

// how see-through cards and panels are, 1 is solid
val PanelOpacityKey = floatPreferencesKey("panelOpacity")

// 1 is the app's own, 0 squares every corner that is not a full circle
val CornerScaleKey = floatPreferencesKey("cornerScale")

// text only, and everything (spacing and sizes too), as multipliers
val TextScaleKey = floatPreferencesKey("textScale")
val UiScaleKey = floatPreferencesKey("uiScale")

// NONE, GRADIENT or WALLPAPER behind every screen
val BackgroundModeKey = stringPreferencesKey("backgroundMode")
val BackgroundColorAKey = intPreferencesKey("backgroundColorA")
val BackgroundColorBKey = intPreferencesKey("backgroundColorB")
val BackgroundDirectionKey = stringPreferencesKey("backgroundDirection")
val BackgroundDimKey = floatPreferencesKey("backgroundDim")

// changes whenever a new wallpaper picture is saved, so the screen knows to load it again
val WallpaperVersionKey = longPreferencesKey("wallpaperVersion")

// Patch 7: global wallpaper scope, bottom bar style & auto contrast
val WallpaperApplyAllPagesKey = booleanPreferencesKey("wallpaperApplyAllPages")
val WallpaperOnSearchKey = booleanPreferencesKey("wallpaperOnSearch")
val WallpaperOnLibraryKey = booleanPreferencesKey("wallpaperOnLibrary")
val BottomBarStyleKey = stringPreferencesKey("bottomBarStyle") // THEME, GLASS, SOLID
val AutoContrastCardsKey = booleanPreferencesKey("autoContrastCards")

object PaletteDefaults {
    val accent = 0xFFE0E0E0.toInt()
    val secondary = 0xFFB0B0B0.toInt()
    val background = 0xFF000000.toInt()
    val panel = 0xFF1A1A1A.toInt()
    val text = 0xFFFFFFFF.toInt()
    val gradientA = 0xFF2B1055.toInt()
    val gradientB = 0xFF0B3954.toInt()
}
