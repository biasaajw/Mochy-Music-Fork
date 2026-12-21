// Theme.kt

package com.mochyy.mochymusic.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score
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
import com.mochyy.mochymusic.constants.WallpaperVersionKey
import com.mochyy.mochymusic.modules.skin.ActiveSkin
import com.mochyy.mochymusic.modules.skin.ActiveTheme
import com.mochyy.mochymusic.ui.component.FlickerTap
import com.mochyy.mochymusic.utils.rememberPreference

val DefaultThemeColor = Color(0xFF8E8E8E)

// mochy renders dark only, the light palette was never finished since large parts of the ui hardcode white text and dark glass so on a light mode phone the app looked broken rather than light, pinned here as one switch instead of being decided at every call site
const val ForceDarkTheme = true

@Composable
fun MochyTheme(
    darkTheme: Boolean = ForceDarkTheme,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    // the studio's settings: each one is clamped here too, so a bad value from an old backup or an edited file can never break the screen
    val (paletteMode) = rememberPreference(PaletteModeKey, defaultValue = "DEFAULT")
    val (paletteAccent) = rememberPreference(PaletteAccentKey, defaultValue = PaletteDefaults.accent)
    val (paletteSecondary) = rememberPreference(PaletteSecondaryKey, defaultValue = PaletteDefaults.secondary)
    val (paletteBackground) = rememberPreference(PaletteBackgroundKey, defaultValue = PaletteDefaults.background)
    val (palettePanel) = rememberPreference(PalettePanelKey, defaultValue = PaletteDefaults.panel)
    val (paletteText) = rememberPreference(PaletteTextKey, defaultValue = PaletteDefaults.text)
    val (panelOpacityPref) = rememberPreference(PanelOpacityKey, defaultValue = 1f)
    val (cornerScalePref) = rememberPreference(CornerScaleKey, defaultValue = 1f)
    val (textScalePref) = rememberPreference(TextScaleKey, defaultValue = 1f)
    val (uiScalePref) = rememberPreference(UiScaleKey, defaultValue = 1f)
    val (backdropMode) = rememberPreference(BackgroundModeKey, defaultValue = "NONE")
    val (backdropColorA) = rememberPreference(BackgroundColorAKey, defaultValue = PaletteDefaults.gradientA)
    val (backdropColorB) = rememberPreference(BackgroundColorBKey, defaultValue = PaletteDefaults.gradientB)
    val (backdropDirection) = rememberPreference(BackgroundDirectionKey, defaultValue = "DIAGONAL")
    // the picture starts at full brightness: 0 means untouched, and the user raises it only if they want to
    val (backdropDimPref) = rememberPreference(BackgroundDimKey, defaultValue = 0f)
    val (wallpaperVersion) = rememberPreference(WallpaperVersionKey, defaultValue = 0L)
    val panelOpacity = panelOpacityPref.coerceIn(0.3f, 1f)
    val cornerScale = cornerScalePref.coerceIn(0f, 1.6f)
    val textScale = textScalePref.coerceIn(0.85f, 1.3f)
    val uiScale = uiScalePref.coerceIn(0.85f, 1.15f)
    val backdropOn = backdropMode == "GRADIENT" || backdropMode == "WALLPAPER"
    // what the background may show through, and on which pages; written by the readability cards in the studio
    val (cardOpacityPref) = rememberPreference(com.mochyy.mochymusic.constants.CardOpacityKey, defaultValue = 0.85f)
    val (backdropPagesPref) = rememberPreference(com.mochyy.mochymusic.constants.BackdropPagesKey, defaultValue = "all")
    val (navBarStylePref) = rememberPreference(com.mochyy.mochymusic.constants.NavBarStyleKey, defaultValue = "theme")
    val (autoContrastPref) = rememberPreference(com.mochyy.mochymusic.constants.AutoContrastKey, defaultValue = true)
    val cardOpacity = cardOpacityPref.coerceIn(0.3f, 1f)

    // dynamic material you colour is only used when asked for in the studio (the default palette stays mochy's own), and only where android has it (api 31)
    val baseColorScheme = run {

        if (darkTheme) {
            if (paletteMode == "SYSTEM" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context)
            } else {
                darkColorScheme(
                    primary = Color(0xFFE0E0E0),
                    onPrimary = Color.Black,
                    primaryContainer = Color(0xFF333333),
                    onPrimaryContainer = Color.White,
                    secondary = Color(0xFFB0B0B0),
                    onSecondary = Color.Black,
                    secondaryContainer = Color(0xFF2C2C2C),
                    onSecondaryContainer = Color.White,
                    background = Color.Black,
                    onBackground = Color.White,
                    surface = Color.Black,
                    onSurface = Color.White,
                    surfaceVariant = Color(0xFF1A1A1A),
                    onSurfaceVariant = Color.White,
                    surfaceTint = Color.Black
                )
            }
        } else {
            lightColorScheme(
                primary = Color.Black,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE0E0E0),
                onPrimaryContainer = Color.Black,
                secondary = Color(0xFF333333),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFCCCCCC),
                onSecondaryContainer = Color.Black,
                background = Color.White,
                onBackground = Color.Black,
                surface = Color.White,
                onSurface = Color.Black,
                surfaceVariant = Color(0xFFF0F0F0),
                onSurfaceVariant = Color.Black,
                surfaceTint = Color.White
            )
        }
    }

    val look = ActiveSkin.theme
    val colorScheme = remember(
        baseColorScheme, pureBlack, darkTheme, look, paletteMode, paletteAccent, paletteSecondary,
        paletteBackground, palettePanel, paletteText, panelOpacity, backdropOn, cardOpacity,
    ) {
        var scheme = if (darkTheme && pureBlack) {
            baseColorScheme.pureBlack(true)
        } else {
            baseColorScheme
        }.withLook(look)
        if (paletteMode == "CUSTOM") {
            scheme = scheme.withUserPalette(
                Color(paletteAccent), Color(paletteSecondary), Color(paletteBackground), Color(palettePanel), Color(paletteText),
            )
        }
        // without a picture the Panel opacity slider thins the panels by itself; over a picture it joins with the
        // card thickness instead of being overwritten by it, so both sliders do something there
        if (panelOpacity < 1f && !backdropOn) scheme = scheme.withPanelOpacity(panelOpacity)
        val surfaceAlpha = (cardOpacity * panelOpacity).coerceIn(0.3f, 1f)
        // a gradient or picture behind the app: every plain background goes clear so it shows, while cards turn translucent
        // by the user's own amount instead of vanishing, so a busy picture never swallows the text sitting on them
        if (backdropOn) {
            scheme = scheme.copy(
                background = Color.Transparent,
                surface = Color.Transparent,
                surfaceVariant = scheme.surfaceVariant.copy(alpha = surfaceAlpha),
                surfaceContainerLowest = scheme.surfaceContainerLowest.copy(alpha = surfaceAlpha),
                surfaceContainerLow = scheme.surfaceContainerLow.copy(alpha = surfaceAlpha),
                surfaceContainer = scheme.surfaceContainer.copy(alpha = surfaceAlpha),
                surfaceContainerHigh = scheme.surfaceContainerHigh.copy(alpha = surfaceAlpha),
                surfaceContainerHighest = scheme.surfaceContainerHighest.copy(alpha = surfaceAlpha),
            )
        }
        scheme
    }

    val resolvedFonts = AppFonts.resolvedFonts()
    val typography = remember(resolvedFonts) { appTypography(resolvedFonts) }

    // the corners mochy draws itself follow this one number, material's own below
    SideEffect { LookShapes.cornerScale = cornerScale }
    // the same pattern for the background: plain helpers (SearchColors.page and friends) read this to know when to stay clear
    SideEffect {
        BackdropRuntime.active = backdropOn
        BackdropRuntime.dim = backdropDimPref.coerceIn(0f, 0.8f)
        BackdropRuntime.pages = backdropPagesPref
        BackdropRuntime.navStyle = navBarStylePref
        BackdropRuntime.autoContrast = autoContrastPref
        BackdropRuntime.cardOpacity = cardOpacity
        BackdropRuntime.panelOpacity = panelOpacity
    }
    val materialShapes = if (LookShapes.square) SquareShapes else scaledShapes(cornerScale)

    // text size and interface size are the same thing the phone's own display settings do: a different density and font scale for everything inside
    val density = LocalDensity.current
    val scaledDensity = remember(density, uiScale, textScale) {
        if (uiScale == 1f && textScale == 1f) density else Density(density.density * uiScale, density.fontScale * textScale)
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = materialShapes,
        ) {
            val themed: @Composable () -> Unit = {
                if (backdropOn) {
                    Box(Modifier.fillMaxSize()) {
                        AppBackdrop(backdropMode, Color(backdropColorA), Color(backdropColorB), backdropDirection, backdropDimPref, wallpaperVersion)
                        content()
                    }
                } else {
                    content()
                }
            }
            // material put its ripple here; a theme that flickers taps puts its flash on every plain tap instead
            if (look?.flickerPress == true) {
                CompositionLocalProvider(LocalIndication provides FlickerTap) {
                    ProvideTextStyle(value = typography.bodyLarge, content = themed)
                }
            } else {
                ProvideTextStyle(
                    value = typography.bodyLarge,
                    content = themed
                )
            }
        }
    }
}

fun Bitmap.extractThemeColor(): Color {
    val colorsToPopulation = Palette.from(this)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = Score.score(colorsToPopulation)
    return Color(rankedColors.first())
}

fun Bitmap.extractGradientColors(): List<Color> {
    val extractedColors = Palette.from(this)
        .maximumColorCount(64)
        .generate()
        .swatches
        .associate { it.rgb to it.population }

    val orderedColors = Score.score(extractedColors, 2, 0xff4285f4.toInt(), true)
        .sortedByDescending { Color(it).luminance() }

    return if (orderedColors.size >= 2)
        listOf(Color(orderedColors[0]), Color(orderedColors[1]))
    else
        listOf(Color(0xFF595959), Color(0xFF0D0D0D))
}

private val DefaultShapes = Shapes()

// material's own cards, sheets, fields and dialogs under a theme that squares every corner
private val SquareShapes = Shapes(
    extraSmall = RoundedCornerShape(0),
    small = RoundedCornerShape(0),
    medium = RoundedCornerShape(0),
    large = RoundedCornerShape(0),
    extraLarge = RoundedCornerShape(0),
)

// a look's theme colours laid over mochy's dark scheme, each one it leaves out stays mochy's
private fun ColorScheme.withLook(look: ActiveTheme?): ColorScheme {
    look ?: return this
    // the locals are named apart from the theme's colours, or the lambdas below would read a local instead of the theme
    val paper = look.color { background } ?: background
    val sheet = look.color { surface } ?: look.color { background } ?: surface
    val text = look.color { ink } ?: onSurface
    val soft = look.color { muted } ?: onSurfaceVariant
    val lit = look.color { accent } ?: primary
    val edge = look.color { line } ?: outline
    // containers stay pure surface when pure outline is on (no grey wash), or low-alpha ink over surface otherwise
    val pureOutline = look.theme.outline.value > 0f
    val container = if (pureOutline) sheet else text.copy(alpha = 0.16f).compositeOver(sheet)
    return copy(
        primary = lit,
        onPrimary = paper,
        primaryContainer = container,
        onPrimaryContainer = text,
        secondary = soft,
        onSecondary = paper,
        secondaryContainer = container,
        onSecondaryContainer = text,
        tertiary = lit,
        onTertiary = paper,
        background = paper,
        onBackground = text,
        surface = sheet,
        onSurface = text,
        surfaceVariant = sheet,
        onSurfaceVariant = soft,
        surfaceTint = sheet,
        surfaceContainerLowest = sheet,
        surfaceContainerLow = sheet,
        surfaceContainer = sheet,
        surfaceContainerHigh = container,
        surfaceContainerHighest = container,
        inverseSurface = text,
        inverseOnSurface = paper,
        outline = edge,
        outlineVariant = if (pureOutline) edge else soft,
    )
}

// the material shapes with every radius scaled the same way as mochy's own corners
private fun scaledShapes(scale: Float): Shapes =
    if (scale == 1f) DefaultShapes else Shapes(
        extraSmall = androidx.compose.foundation.shape.RoundedCornerShape((4f * scale).dp),
        small = androidx.compose.foundation.shape.RoundedCornerShape((8f * scale).dp),
        medium = androidx.compose.foundation.shape.RoundedCornerShape((12f * scale).dp),
        large = androidx.compose.foundation.shape.RoundedCornerShape((16f * scale).dp),
        extraLarge = androidx.compose.foundation.shape.RoundedCornerShape((28f * scale).dp),
    )

private fun readableOn(color: Color): Color = if (color.luminance() > 0.5f) Color.Black else Color.White

// the user's own five colours laid over the scheme: accent, secondary, the app background, the cards and panels, and the text
private fun ColorScheme.withUserPalette(accent: Color, secondary: Color, backdrop: Color, panel: Color, text: Color): ColorScheme {
    val container = text.copy(alpha = 0.14f).compositeOver(panel)
    val soft = text.copy(alpha = 0.7f)
    return copy(
        primary = accent,
        onPrimary = readableOn(accent),
        primaryContainer = container,
        onPrimaryContainer = text,
        secondary = secondary,
        onSecondary = readableOn(secondary),
        secondaryContainer = container,
        onSecondaryContainer = text,
        tertiary = accent,
        onTertiary = readableOn(accent),
        background = backdrop,
        onBackground = text,
        surface = backdrop,
        onSurface = text,
        surfaceVariant = panel,
        onSurfaceVariant = soft,
        surfaceTint = backdrop,
        surfaceContainerLowest = backdrop,
        surfaceContainerLow = panel,
        surfaceContainer = panel,
        surfaceContainerHigh = container,
        surfaceContainerHighest = container,
        inverseSurface = text,
        inverseOnSurface = backdrop,
        outline = text.copy(alpha = 0.5f),
        outlineVariant = text.copy(alpha = 0.25f),
    )
}

// cards and panels let some of what is behind them through
private fun ColorScheme.withPanelOpacity(opacity: Float): ColorScheme = copy(
    surfaceVariant = surfaceVariant.copy(alpha = opacity),
    surfaceContainerLowest = surfaceContainerLowest.copy(alpha = opacity),
    surfaceContainerLow = surfaceContainerLow.copy(alpha = opacity),
    surfaceContainer = surfaceContainer.copy(alpha = opacity),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = opacity),
    surfaceContainerHighest = surfaceContainerHighest.copy(alpha = opacity),
)

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
