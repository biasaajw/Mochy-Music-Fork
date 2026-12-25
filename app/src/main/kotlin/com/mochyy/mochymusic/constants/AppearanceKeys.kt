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

// ---- feature patch 7: the app background reaching every screen, plus reachability controls ----

// which pages may show the picture or gradient: "all", or a comma separated list of home/search/library/settings
val BackdropPagesKey = stringPreferencesKey("backdropPages")

// how solid cards and panels stay while a picture is behind them, 1 is fully solid
val CardOpacityKey = floatPreferencesKey("cardOpacity")

// how the bottom bar sits over the picture: "theme", "glass" or "solid"
val NavBarStyleKey = stringPreferencesKey("navBarStyle")

// keeps labels readable over a busy picture by adding a scrim where the contrast would fail
val AutoContrastKey = androidx.datastore.preferences.core.booleanPreferencesKey("autoContrast")

// how soft the join between the home banner and the list under it is, 0 is a hard edge
val HeroSeamKey = floatPreferencesKey("heroSeamStrength")

// which detail level the studio page was left on, so it opens where the user stopped instead of back at Basic
val StudioLevelKey = stringPreferencesKey("studioLevel")

// "preset" while a Looks preset or a Performance preset is in charge, "editorial" while Editorial dan advance is;
// the two sides dim and switch off each other the way the Warna & tema group asks
val AppearanceSideKey = stringPreferencesKey("appearanceSide")

// Patch 10: the wallpaper editor's crop and look. Crop is the part of the picture shown, as fractions of its width and height
val WallpaperCropXKey = floatPreferencesKey("wallpaperCropX")
val WallpaperCropYKey = floatPreferencesKey("wallpaperCropY")
val WallpaperCropWKey = floatPreferencesKey("wallpaperCropW")
val WallpaperCropHKey = floatPreferencesKey("wallpaperCropH")
val WallpaperBlurKey = floatPreferencesKey("wallpaperBlur")
val WallpaperBrightnessKey = floatPreferencesKey("wallpaperBrightness")
val WallpaperContrastKey = floatPreferencesKey("wallpaperContrast")
val WallpaperSaturationKey = floatPreferencesKey("wallpaperSaturation")
val WallpaperGrayKey = androidx.datastore.preferences.core.booleanPreferencesKey("wallpaperGray")

// Patch 12: the picture can be turned to any angle and mirrored, before the crop is taken
val WallpaperRotationKey = floatPreferencesKey("wallpaperRotation")
val WallpaperFlipHKey = androidx.datastore.preferences.core.booleanPreferencesKey("wallpaperFlipH")
val WallpaperFlipVKey = androidx.datastore.preferences.core.booleanPreferencesKey("wallpaperFlipV")

// Patch 12: which part of the picture each bar shows. "coordinated" keeps each bar on the part of the page behind it,
// "custom" uses the three sample keys below, each as "x,y,zoom" in fractions of the picture
val WallpaperBarRuleKey = stringPreferencesKey("wallpaperBarRule")
val WallpaperBarSampleBottomKey = stringPreferencesKey("wallpaperBarSampleBottom")
val WallpaperBarSampleMiniKey = stringPreferencesKey("wallpaperBarSampleMini")
val WallpaperBarSampleTopKey = stringPreferencesKey("wallpaperBarSampleTop")

// Patch 12: the shape of the bars and the edge of their glass, "slab"/"rambut" being what Mochy always had
val BarShapeKey = stringPreferencesKey("barShape")
val BarTextureKey = stringPreferencesKey("barTexture")

// Patch 13: how thick the glass sits, 1 being Mochy's own frost and lower values letting more of the picture through
val GlassDensityKey = floatPreferencesKey("glassDensity")
