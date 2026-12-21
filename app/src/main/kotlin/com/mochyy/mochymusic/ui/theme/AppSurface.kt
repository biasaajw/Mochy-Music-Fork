// AppSurface.kt

package com.mochyy.mochymusic.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Which page is being drawn, so the background can be allowed on some and not on others. */
enum class AppPage { HOME, SEARCH, LIBRARY, SETTINGS, OTHER }

/**
 * The one place that decides how much of the app background (a picture, or a gradient) is allowed through.
 *
 * The values are written once by MochyTheme and then read from plain, non composable helpers too, the same way
 * LookShapes.cornerScale already works. That is what lets a single function such as SearchColors.page answer
 * "should I stay clear" for every screen at once instead of each screen deciding for itself.
 */
@Stable
object BackdropRuntime {
    /** true while a picture or gradient sits behind the whole app */
    var active by mutableStateOf(false)

    /** how far the picture itself is darkened, 0 is untouched */
    var dim by mutableStateOf(0f)

    /** "all" or a comma separated list of pages */
    var pages by mutableStateOf("all")

    /** "theme", "glass" or "solid" for the bottom bar */
    var navStyle by mutableStateOf("theme")

    /** adds a scrim where a busy picture would swallow a label */
    var autoContrast by mutableStateOf(true)

    /** how solid cards and panels stay over the picture, 0.3 to 1 */
    var cardOpacity by mutableStateOf(0.85f)

    /** the user's Panel opacity slider (0.3 to 1); multiplies with the card thickness on top of a picture */
    var panelOpacity by mutableStateOf(1f)

    /** average brightness of the picture, 0 to 1; drives the automatic contrast */
    var imageLuminance by mutableStateOf(0f)

    fun pageVisible(page: AppPage): Boolean {
        if (!active) return false
        val raw = pages.trim()
        if (raw.isEmpty() || raw.equals("all", ignoreCase = true)) return true
        return raw.split(',').any { it.trim().equals(page.name, ignoreCase = true) }
    }

    /** a screen's own fill: clear while something is behind everything, so the picture is never cut by a black sheet */
    fun pageFill(fallback: Color, page: AppPage = AppPage.OTHER): Color =
        if (pageVisible(page)) Color.Transparent else fallback

    /**
     * Cards and panels keep a body of their own, otherwise text over a photo turns unreadable.
     *
     * The user's thickness is the base. Automatic contrast then lifts it only as far as the picture is bright,
     * which is the part that makes the switch do something a person can actually see: a dark picture gets almost
     * no lift, a white one gets a noticeably denser card.
     */
    fun panelFill(fallback: Color): Color {
        if (!active) return fallback
        val lift = if (autoContrast) (imageLuminance - 0.5f).coerceAtLeast(0f) * 0.55f else 0f
        // the thickness and the Panel opacity slider both decide how much of the picture stays visible
        return fallback.copy(alpha = ((cardOpacity * panelOpacity) + lift).coerceIn(0.3f, 1f))
    }

    /** the dark wash the search screen puts under its working content while the field is being typed in */
    fun searchScrim(): Color =
        if (!active || !autoContrast || !pageVisible(AppPage.SEARCH)) Color.Transparent
        else Color.Black.copy(alpha = (0.45f + (imageLuminance - 0.5f).coerceAtLeast(0f) * 0.25f).coerceIn(0.3f, 0.62f))

    /** the bottom bar: solid like before, mostly clear, or frosted */
    fun navFill(fallback: Color): Color {
        if (!active) return fallback
        val lift = if (autoContrast) (imageLuminance - 0.5f).coerceAtLeast(0f) * 0.35f else 0f
        return when {
            navStyle.equals("solid", ignoreCase = true) -> fallback
            navStyle.equals("glass", ignoreCase = true) -> fallback.copy(alpha = (0.55f + lift).coerceAtMost(1f))
            else -> fallback.copy(alpha = (0.78f + lift).coerceAtMost(1f))
        }
    }

    /** a soft dark wash used behind text that sits straight on the picture */
    fun scrim(strength: Float = 1f, base: Color = Color.Black): Color =
        if (!active || !autoContrast) Color.Transparent
        else base.copy(alpha = (0.22f * strength).coerceIn(0f, 0.5f))
}

/**
 * The join between the home banner and the section under it.
 *
 * It fades to transparent and not to a dark colour, so what appears at the lower edge is the user's own picture
 * rather than a black strip. It is drawn whatever the scroll position is, which is what stops the hard edge that
 * used to appear as soon as the list came to rest at the very top.
 */
@Composable
internal fun HeroSeamFade(
    strength: Float,
    height: Dp = 84.dp,
    modifier: Modifier = Modifier,
) {
    val s = strength.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.55f * s),
                    0.55f to Color.Black.copy(alpha = 0.20f * s),
                    1f to Color.Transparent,
                )
                onDrawBehind {
                    if (s > 0f) drawRect(brush = brush)
                }
            },
    )
}
