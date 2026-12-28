// ExpressiveWave.kt
// F6 — "Ekspresif wave": the maths behind the filled, two-layer wave seek bar,
// kept as pure functions so they can be unit tested without android graphics.

package com.mochyy.mochymusic.ui.component

import kotlin.math.PI
import kotlin.math.sin

/** one full loop of the animation; every layer runs a whole number of cycles inside it */
internal const val WaveLoopMillis = 3720L

/** tallest point of each layer above the track, in dp: back, middle, front */
internal val WavePeaksDp = floatArrayOf(9.5f, 8f, 6.5f)

/** the underside swings less than the top, so the bar still reads as one line */
internal const val WaveBottomShare = 0.75f

// height of one edge of one layer at xDp, 0 to 1. layer 0 is the back, 2 the front. both edges of
// a layer share wavelength and speed, so they flow together; only their phase differs.
internal fun expressiveWaveHeight(xDp: Float, loop: Float, layer: Int, bottom: Boolean): Float {
    val twoPi = (2.0 * PI).toFloat()
    val shift = if (bottom) 2.6f else 0f
    val main = when (layer) {
        0 -> sin(twoPi * (xDp / 96f - 3f * loop) + 4f + shift)
        1 -> sin(twoPi * (xDp / 80f - 3f * loop) + 2.1f + shift)
        else -> sin(twoPi * (xDp / 64f - 4f * loop) + shift)
    }
    val swell = sin(twoPi * (xDp / 160f - 2f * loop) + layer * 1.7f + shift)
    return (0.55f + 0.30f * main + 0.15f * swell).coerceIn(0f, 1f)
}

/** length over which the wave sinks into the track at both ends, in dp */
internal const val WaveTaperDp = 24f

// 0 at both ends of the played part, easing up to 1
internal fun expressiveWaveTaper(xDp: Float, endDp: Float): Float {
    val t = (minOf(xDp, endDp - xDp) / WaveTaperDp).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** length used for a chorus that is stored with its start only */
internal const val DefaultReffMillis = 20_000L

// chorus ("reff") parts stored as "start-end" or "start" in milliseconds, comma separated;
// junk and empty parts are skipped, not fatal
internal fun parseReffSegments(raw: String?): List<LongRange> =
    raw?.split(',')?.mapNotNull { token ->
        val parts = token.split('-').map { it.trim().toLongOrNull() }
        val start = parts[0] ?: return@mapNotNull null
        val end = when (parts.size) {
            1 -> start + DefaultReffMillis
            2 -> parts[1] ?: return@mapNotNull null
            else -> return@mapNotNull null
        }
        if (end > start) start..end else null
    } ?: emptyList()

// where a position sits on the bar, 0 to 1; an unknown duration pins it to the start
internal fun reffRatio(markerMs: Long, durationMs: Long): Float =
    if (durationMs <= 0L) 0f else (markerMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

/** soft edge of the pause/play sweep, in dp */
internal const val WaveSweepEdgeDp = 48f

// how much of the wave is left at xDp while it stops or starts, one point after another from the
// left. sweep runs 0 (paused) to 1 (playing); playing says which way it is heading.
internal fun expressiveWaveSweep(xDp: Float, lengthDp: Float, sweep: Float, playing: Boolean): Float {
    val travel = lengthDp + WaveSweepEdgeDp
    val distance = if (playing) sweep * travel - xDp else xDp - (1f - sweep) * travel + WaveSweepEdgeDp
    return (distance / WaveSweepEdgeDp).coerceIn(0f, 1f)
}
