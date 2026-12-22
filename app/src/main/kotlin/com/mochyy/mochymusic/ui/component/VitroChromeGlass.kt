// VitroChromeGlass.kt

package com.mochyy.mochymusic.ui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.modules.skin.ActiveGlass
import com.mochyy.mochymusic.ui.theme.LookTheme

/**
 * Mochy's own liquid-glass bar style (the "Kaca" option): a built-in AGSL shader inspired by the look of Vitro —
 * a rounded glass pill with a bent edge, colour fringe, lit rim, inner glow and a slight colour lift. It needs no
 * module or pack: the shader lives here and falls back to Mochy's normal frosted glass below Android 13.
 */
private const val BuiltInGlassShader = """
uniform shader content;
uniform float2 size;
uniform float margin;
uniform float radius;
uniform float density;
uniform float quality;
uniform float kind;
layout(color) uniform half4 chrome;
layout(color) uniform half4 accent;

uniform float bevel;
uniform float depth;
uniform float falloff;
uniform float dispersion;
uniform float saturation;
uniform float veil;
uniform float highlight;
uniform float rimFloor;
uniform float rimWidth;
uniform float rimVivid;
uniform float rimCorners;
uniform float glow;
uniform float glowWidth;
uniform float tintAlpha;
uniform float dimming;

float signedDistance(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

float2 outward(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + float2(r);
    float2 s = float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    if (q.x > 0.0 && q.y > 0.0) {
        return normalize(q) * s;
    }
    return q.x > q.y ? float2(s.x, 0.0) : float2(0.0, s.y);
}

half4 main(float2 coord) {
    float2 c = size * 0.5;
    float2 halfSize = size * 0.5 - float2(margin);
    float2 p = coord - c;

    float sd = signedDistance(p, halfSize, radius);
    float cover = 1.0 - smoothstep(-0.75, 0.75, sd);
    if (cover <= 0.0) {
        return half4(0.0);
    }

    float inset = max(-sd, 0.0);
    float bevelPx = max(bevel * density, 1.0);
    float slope = 1.0 - clamp(inset / bevelPx, 0.0, 1.0);

    float2 shift = float2(0.0);
    float edge = 0.0;
    float rimPx = max(rimWidth * density, 0.5);
    if (inset < max(bevelPx, rimPx + density)) {
        float2 dir = outward(p, halfSize, radius);
        shift = -dir * depth * density * pow(slope, falloff);
        float rim = 1.0 - smoothstep(0.3 * density, rimPx + 0.5 * density, inset);
        float facing = -0.7071 * (dir.x + dir.y);
        float lit = abs(facing);
        lit = mix(lit, smoothstep(0.7, 1.0, lit), rimCorners);
        edge = rim * (rimFloor + (1.0 - rimFloor) * lit) * highlight;
    }

    float2 lo = float2(0.5);
    float2 hi = size - float2(0.5);
    float fringe = 2.0 * dispersion;
    float3 color;
    if (quality < 0.5 || fringe == 0.0 || slope == 0.0) {
        color = float3(content.eval(clamp(coord + shift, lo, hi)).rgb);
    } else {
        color = float3(
            content.eval(clamp(coord + shift * (1.0 - fringe), lo, hi)).r,
            content.eval(clamp(coord + shift, lo, hi)).g,
            content.eval(clamp(coord + shift * (1.0 + fringe), lo, hi)).b
        );
    }

    float3 weights = float3(0.2126, 0.7152, 0.0722);
    if (saturation != 1.0) {
        color = max(mix(float3(dot(color, weights)), color, saturation), 0.0);
    }
    float luma = min(dot(color, weights), 1.0);

    // liquid glass deepens the picture a little and lifts the darkest parts, so the bar reads as glass over anything
    float3 deep = color * (1.0 + veil);
    if (veil >= 0.0) {
        float t = 1.0 - luma;
        float t2 = t * t;
        float t4 = t2 * t2;
        float t8 = t4 * t4;
        float lift = 0.16 * t8 * t8;
        float k = max(luma - 0.35, 0.0);
        float shade = k * sqrt(k);
        deep = max(color * (1.0 + 0.08 * veil) + veil * (lift - shade), 0.0);
    }
    if (edge > 0.0) {
        float3 seen = min(deep, 1.0);
        float deepLit = clamp(dot(seen, weights), 0.02, 1.0);
        float3 vivid = max(mix(float3(deepLit), seen, 1.0 + rimVivid * edge), 0.0);
        deep += max(vivid * (1.0 + edge * (0.35 + 0.12 / deepLit)) - seen, 0.0);
    }
    color = deep;

    if (glow > 0.0) {
        float glowPx = max(glowWidth * density, 1.0);
        if (inset < glowPx) {
            float g = 1.0 - smoothstep(0.0, glowPx, inset);
            color += float3(g * sqrt(g) * glow);
        }
    }
    if (tintAlpha > 0.0) {
        color = mix(color, float3(chrome.rgb), tintAlpha);
    }
    if (dimming > 0.0) {
        color *= 1.0 - dimming;
    }
    if (inset < 2.5) {
        color = mix(color, float3(1.0), 0.05 * (1.0 - smoothstep(1.6, 2.4, inset)));
    }
    color = clamp(color, 0.0, 1.0);
    return half4(half3(color * cover), half(cover));
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun builtInVitroGlass(): ActiveGlass? {
    val compiled = runCatching { createAgslShader(BuiltInGlassShader) }.getOrNull() ?: return null
    return ActiveGlass(
        moduleId = "builtin.liquid-glass",
        shader = compiled,
        blurDp = 3.5f,
        marginDp = 4f,
        uniforms = mapOf(
            "bevel" to 14f,
            "depth" to 20f,
            "falloff" to 2f,
            "dispersion" to 0f,
            "saturation" to 1.12f,
            "veil" to 0.35f,
            "highlight" to 0.85f,
            "rimFloor" to 0.11f,
            "rimWidth" to 1.2f,
            "rimVivid" to 0.58f,
            "rimCorners" to 0f,
            "glow" to 0.03f,
            "glowWidth" to 14f,
            "tintAlpha" to 0.32f,
            "dimming" to 0f,
        ),
        outline = false,
        shadow = true,
        drawsPill = false,
        isNative = true,
        fallback = null,
        shaderSource = BuiltInGlassShader,
    )
}

/**
 * The built-in liquid-glass chrome for the Kaca bottom bar style. Android 13+ runs the AGSL shader; older phones
 * keep Mochy's normal frosted chrome so nothing can crash for want of a shader.
 */
@Composable
internal fun VitroChromeGlass(
    state: GlassState,
    pureBlack: Boolean,
    accentWash: (() -> Color)?,
    modifier: Modifier = Modifier,
    surface: ChromeSurface = ChromeSurface.NavBar,
    pill: ((Size) -> ChromePill?)? = null,
    obscured: (() -> Boolean)? = null,
) {
    if (LookTheme.noBlur) {
        Box(modifier = modifier.fillMaxSize().background(LookTheme.cardFill(Color.Black)))
        return
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        FrostedChromeGlass(state, pureBlack, accentWash, modifier, surface, pill, obscured = obscured)
        return
    }
    val glass = remember { builtInVitroGlass() }
    state.drawGeneration
    val backdropReady = state.renderNode?.let { glassNodeHasContent(it) } ?: false
    if (glass == null || !backdropReady) {
        FrostedChromeGlass(state, pureBlack, accentWash, modifier, surface, pill, obscured = obscured)
        return
    }
    Api33VitroGlass(state, glass, pureBlack, accentWash, surface, modifier, pill)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Api33VitroGlass(
    state: GlassState,
    glass: ActiveGlass,
    pureBlack: Boolean,
    accentWash: (() -> Color)?,
    surface: ChromeSurface,
    modifier: Modifier,
    pill: ((Size) -> ChromePill?)?,
) {
    ModuleChromeGlass(state, glass, pureBlack, accentWash, surface, modifier, pill)
}
