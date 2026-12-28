// WidgetLookTest.kt
// F7 — unit tests for the widget look maths. Also fixes the lightness test that shipped with
// F6: 0 is the untouched value, not 50.

package com.mochyy.mochymusic.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLookTest {

    @Test
    fun `plain background is black when asked and follows the theme otherwise`() {
        assertEquals(0xFF060606.toInt(), plainBackground(plainBlack = true, isNightTheme = true))
        assertEquals(0xFF141414.toInt(), plainBackground(plainBlack = false, isNightTheme = true))
        assertEquals(0xFFF2F2F2.toInt(), plainBackground(plainBlack = false, isNightTheme = false))
    }

    @Test
    fun `color style prefers the cover accent untouched`() {
        val config = WidgetLookConfig(style = WidgetLookStyle.COLOR, useCoverColor = true, lightness = 50)
        assertEquals(0xFF205080.toInt(), colorBackground(config, 0xFF205080.toInt()))
    }

    @Test
    fun `color style falls back to the preset's gradient mid point`() {
        val config = WidgetLookConfig(
            style = WidgetLookStyle.COLOR,
            useCoverColor = true,
            preset = WidgetLookPreset.MALAM,
            lightness = 50,
        )
        val background = colorBackground(config, null)
        // malam spans 0A0A1A..1A1A2E, so the mix sits between them on every channel
        assertTrue(((background shr 16) and 0xFF) in 0x0A..0x1A)
        assertTrue(((background shr 8) and 0xFF) in 0x0A..0x1A)
        assertTrue((background and 0xFF) in 0x1A..0x2E)
        // gradasi (no cover colour at all) uses the preset the same way
        assertEquals(background, colorBackground(config.copy(useCoverColor = false), 0xFF205080.toInt()))
    }

    @Test
    fun `lightness shifts brightness while keeping the colour's order`() {
        val color = 0xFF804020.toInt()
        // 0 is untouched, + brightens, - darkens, both clamped at the ends
        assertEquals(color, applyLightness(color, 0))
        assertTrue(((applyLightness(color, 10) shr 16) and 0xFF) > ((color shr 16) and 0xFF))
        assertTrue(((applyLightness(color, -10) shr 16) and 0xFF) < ((color shr 16) and 0xFF))
        assertEquals(0xFF, (applyLightness(0xFF101010.toInt(), 100) shr 16) and 0xFF)
        assertEquals(0, (applyLightness(0xFF101010.toInt(), -100) shr 16) and 0xFF)
        // the look's own scale keeps 50 as the untouched middle
        assertEquals(color, applyLightness(color, 50 - 50))
    }

    @Test
    fun `presets keep their day and night characters`() {
        // only Siang is a light look; the rest are night looks
        assertTrue(presetColors(WidgetLookPreset.SIANG).top and 0xFF > 0xE0)
        listOf(WidgetLookPreset.MALAM, WidgetLookPreset.EMBUN, WidgetLookPreset.KRISTAL, WidgetLookPreset.SENJA)
            .forEach { preset -> assertTrue("$preset should be dark", presetColors(preset).bottom and 0xFF < 0x40) }
    }

    @Test
    fun `glass blur is lighter when clear is picked`() {
        assertTrue(glassBlurRadius(glassClear = true) < glassBlurRadius(glassClear = false))
    }

    @Test
    fun `defaults are stable`() {
        val defaults = WidgetLookConfig.DEFAULT
        assertEquals(WidgetLookStyle.GLASS, defaults.style)
        assertEquals(WidgetLookPreset.MALAM, defaults.preset)
        assertTrue(defaults.lyric && defaults.nextLine && defaults.progress && defaults.like && defaults.textSize == 1 && defaults.cover)
        assertEquals(50, defaults.lightness)
        // and the lightness maths agrees with the default, so the default draws untouched
        assertEquals(0xFF404040.toInt(), applyLightness(0xFF404040.toInt(), defaults.lightness - 50))
    }
}
