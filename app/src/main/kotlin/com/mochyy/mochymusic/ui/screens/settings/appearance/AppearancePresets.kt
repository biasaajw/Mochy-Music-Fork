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
