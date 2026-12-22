// SearchScrim.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.ui.theme.BackdropRuntime

/**
 * A soft dark wash behind the content of any search field in the app while someone is typing, the same one the
 * Search page uses. It draws behind the element's children so the page background stays visible when the field is
 * closed, and the wash follows Kontras otomatis and the wallpaper brightness.
 */
@androidx.compose.runtime.Composable
fun Modifier.searchScrim(active: Boolean): Modifier {
    val scrim = BackdropRuntime.searchScrim()
    val alpha by animateFloatAsState(if (active) 1f else 0f, tween(180), label = "searchScrimAlpha")
    if (scrim == Color.Transparent || alpha <= 0.001f) return this
    return drawBehind { drawRect(scrim.copy(alpha = scrim.alpha * alpha)) }
}
