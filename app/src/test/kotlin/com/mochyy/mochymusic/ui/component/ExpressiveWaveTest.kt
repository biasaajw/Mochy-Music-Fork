// ExpressiveWaveTest.kt
// F6 — unit tests for the expressive wave maths and the chorus marker parsing.

package com.mochyy.mochymusic.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExpressiveWaveTest {

    @Test
    fun `wave height stays between zero and one`() {
        for (x in 0..400) {
            for (step in 0..20) {
                for (layer in 0..2) {
                    val h = expressiveWaveHeight(x.toFloat(), step / 20f, layer, step % 2 == 0)
                    assertTrue("height $h at x=$x", h in 0f..1f)
                }
            }
        }
    }

    @Test
    fun `wave is seamless across clock loops`() {
        for (x in 0..400 step 7) {
            for (layer in 0..2) {
                val start = expressiveWaveHeight(x.toFloat(), 0f, layer, true)
                val end = expressiveWaveHeight(x.toFloat(), 1f, layer, true)
                assertTrue("seam at x=$x", abs(start - end) < 1e-3f)
            }
        }
    }

    @Test
    fun `pause settles and play wakes from left to right`() {
        assertTrue(expressiveWaveSweep(20f, 300f, 0.5f, false) < expressiveWaveSweep(280f, 300f, 0.5f, false))
        assertTrue(expressiveWaveSweep(20f, 300f, 0.5f, true) > expressiveWaveSweep(280f, 300f, 0.5f, true))
        assertEquals(0f, expressiveWaveSweep(300f, 300f, 0f, false), 1e-6f)
        assertEquals(1f, expressiveWaveSweep(300f, 300f, 1f, true), 1e-6f)
    }

    @Test
    fun `wave sinks into the track at both ends`() {
        assertEquals(0f, expressiveWaveTaper(0f, 200f), 1e-6f)
        assertEquals(0f, expressiveWaveTaper(200f, 200f), 1e-6f)
        assertEquals(1f, expressiveWaveTaper(100f, 200f), 1e-6f)
    }

    @Test
    fun `chorus parsing keeps valid parts and drops the junk`() {
        assertEquals(emptyList<LongRange>(), parseReffSegments(null))
        assertEquals(emptyList<LongRange>(), parseReffSegments(" , ,,"))
        assertEquals(listOf(1_000L..9_000L), parseReffSegments("1000-9000"))
        assertEquals(listOf(45_000L..65_000L), parseReffSegments("abc, 45000, -5000, 9-1"))
    }

    @Test
    fun `marker ratio lands where it should on the bar`() {
        assertEquals(0.5f, reffRatio(60_000, 120_000), 1e-6f)
        assertEquals(0f, reffRatio(60_000, 0), 1e-6f)
        assertEquals(0f, reffRatio(60_000, -1), 1e-6f)
        assertEquals(1f, reffRatio(999_999, 120_000), 1e-6f)
        assertEquals(0f, reffRatio(-1, 120_000), 1e-6f)
    }

    @Test
    fun `expressive wave style is registered with a label`() {
        val style = SeekBarStyle.EXPRESSIVE_WAVE
        assertEquals("Expressive wave", style.displayName)
        assertTrue(style.labelRes != 0)
    }
}
