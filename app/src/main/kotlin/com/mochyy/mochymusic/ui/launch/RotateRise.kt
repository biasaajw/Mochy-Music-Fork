// RotateRise.kt

package com.mochyy.mochymusic.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Patch 13: turning the phone over is the one moment the page is rebuilt anyway, so the blocks come back in one after
 * another instead of all at once — the same idea as the launch intro, borrowed from zyx's `rotateEnter`, at 45 ms a
 * block. Only a rotation starts it; the first composition of a page is left to the page's own entry.
 */
@Composable
fun Modifier.rotateRise(order: Int, distance: Dp = 16.dp): Modifier = composed {
    if (!com.mochyy.mochymusic.ui.utils.AppMotion.enabled) return@composed this
    val orientation = LocalConfiguration.current.orientation
    val progress = remember { Animatable(1f) }
    var lastOrientation by remember { mutableIntStateOf(orientation) }
    // the gap between blocks is a plain delay, so it has to read the same animation speed the springs do; at zero the
    // switch is off and the whole thing is skipped above
    val scale = com.mochyy.mochymusic.ui.utils.AppMotion.durationScale.scaleFactor
    val gap = (order.coerceAtLeast(0) * 45L * scale).toLong()
    LaunchedEffect(orientation) {
        if (orientation == lastOrientation) return@LaunchedEffect
        lastOrientation = orientation
        progress.snapTo(0f)
        if (gap > 0L) delay(gap)
        progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 380f))
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * distance.toPx()
    }
}
