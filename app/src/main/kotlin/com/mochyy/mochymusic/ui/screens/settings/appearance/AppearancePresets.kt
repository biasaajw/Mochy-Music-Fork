// AppearancePresets.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

// a ready-made look: a few values of the studio's tokens. Values a token cannot take are skipped when it is applied, and a preset is only data, so one more is one more entry here
internal class Preset(val id: String, val name: String, val description: String, val values: Map<String, String>)

internal object AppearancePresets {
    val looks: List<Preset> = listOf(
        Preset(
            "mochy-original", "Mochy original", "Back to the app's own colors, sizes, corners and background",
            mapOf(
                "palettemode" to "DEFAULT", "backgroundmode" to "NONE", "panelopacity" to "1.0", "textscale" to "1.0",
                "uiscale" to "1.0", "cornerscale" to "1.0",
            ),
        ),
        Preset(
            "midnight-blue", "Midnight Blue", "Deep navy with a soft blue accent",
            mapOf(
                "palettemode" to "CUSTOM", "paletteaccent" to "#5B8CFF", "palettesecondary" to "#8FA6D9", "palettebackground" to "#0A0F1E",
                "palettepanel" to "#141B30", "palettetext" to "#E8ECF8", "backgroundmode" to "NONE", "panelopacity" to "1.0",
            ),
        ),
        Preset(
            "forest", "Forest", "Dark green with a fresh leaf accent",
            mapOf(
                "palettemode" to "CUSTOM", "paletteaccent" to "#5FD068", "palettesecondary" to "#9BC9A3", "palettebackground" to "#08120C",
                "palettepanel" to "#11201A", "palettetext" to "#E6F2E8", "backgroundmode" to "NONE", "panelopacity" to "1.0",
            ),
        ),
        Preset(
            "wine", "Wine", "Dark burgundy with a rose accent",
            mapOf(
                "palettemode" to "CUSTOM", "paletteaccent" to "#F06292", "palettesecondary" to "#D9A0B3", "palettebackground" to "#14080C",
                "palettepanel" to "#24121A", "palettetext" to "#F6E8EC", "backgroundmode" to "NONE", "panelopacity" to "1.0",
            ),
        ),
        Preset(
            "aurora", "Aurora", "A purple to teal gradient behind see-through panels",
            mapOf(
                "palettemode" to "CUSTOM", "paletteaccent" to "#8B80F9", "palettesecondary" to "#B5AEF5", "palettebackground" to "#0E0B1F",
                "palettepanel" to "#1B1633", "palettetext" to "#F0EEFF", "backgroundmode" to "GRADIENT", "bgcolora" to "#2B1055",
                "bgcolorb" to "#0B3954", "bgdirection" to "DIAGONAL", "bgdim" to "0.0", "panelopacity" to "0.7",
            ),
        ),
        Preset(
            "premium-modern", "Premium Modern", "Soft glass, rounded covers and a calm pace",
            mapOf(
                "dynamictheme" to "true", "pureblack" to "false", "blur" to "true", "blurquality" to "HIGH", "blurstrength" to "28",
                "progressiveblur" to "true", "elementblur" to "true", "coverrounding" to "20", "animations" to "true",
                "animationspeed" to "1.0", "lyricsbloom" to "true", "lyricsglow" to "false",
            ),
        ),
        Preset(
            "clean-minimal", "Clean Minimal", "No glass, no glow, small corners, quick motion",
            mapOf(
                "dynamictheme" to "false", "pureblack" to "false", "blur" to "false", "progressiveblur" to "false",
                "elementblur" to "false", "coverrounding" to "8", "animationspeed" to "1.3", "lyricsbloom" to "false",
                "lyricsglow" to "false", "lyricssoftlight" to "false",
            ),
        ),
        Preset(
            "dark-cinematic", "Dark Cinematic", "True black, strong glass and slow, film-like motion",
            mapOf(
                "darkmode" to "ON", "pureblack" to "true", "dynamictheme" to "true", "blur" to "true", "blurquality" to "HIGH",
                "blurstrength" to "36", "progressiveblur" to "true", "elementblur" to "true", "coverrounding" to "12",
                "animationspeed" to "0.8", "lyricsbloom" to "true", "lyricsglow" to "true",
            ),
        ),
        Preset(
            "glass-interface", "Glass Interface", "Heavy frosted panels over everything",
            mapOf(
                "blur" to "true", "blurquality" to "HIGH", "blurstrength" to "45", "progressiveblur" to "true",
                "elementblur" to "true", "coverrounding" to "28", "pureblack" to "false", "animationspeed" to "1.0",
            ),
        ),
        Preset(
            "dynamic-material", "Dynamic Material", "Colors taken from the cover art, flat surfaces",
            mapOf(
                "dynamictheme" to "true", "pureblack" to "false", "coverrounding" to "24", "blur" to "false",
                "elementblur" to "false", "animationspeed" to "1.0",
            ),
        ),
        Preset(
            "editorial", "Editorial", "Square covers, airy lyrics, brisk transitions",
            mapOf(
                "coverrounding" to "0", "blur" to "false", "elementblur" to "false", "progressiveblur" to "false",
                "animationspeed" to "1.2", "lyricslinespacing" to "1.5", "dynamictheme" to "false",
            ),
        ),
    )

    // how heavy the effects are, for phones that struggle or ones that do not
    val performance: List<Preset> = listOf(
        Preset(
            "battery-saver", "Battery Saver", "No blur, no glow, no animation",
            mapOf(
                "blur" to "false", "progressiveblur" to "false", "elementblur" to "false", "blurquality" to "LOW",
                "animations" to "false", "highrefreshrate" to "false", "lyricsbloom" to "false", "lyricsglow" to "false",
            ),
        ),
        Preset(
            "balanced", "Balanced", "Light blur and normal animation",
            mapOf(
                "blur" to "true", "blurquality" to "LOW", "blurstrength" to "20", "progressiveblur" to "true",
                "elementblur" to "false", "animations" to "true", "animationspeed" to "1.0",
            ),
        ),
        Preset(
            "visual-quality", "Visual Quality", "Every effect on, at full quality",
            mapOf(
                "blur" to "true", "blurquality" to "HIGH", "blurstrength" to "30", "progressiveblur" to "true",
                "elementblur" to "true", "animations" to "true", "highrefreshrate" to "true", "lyricsbloom" to "true",
            ),
        ),
    )
}
