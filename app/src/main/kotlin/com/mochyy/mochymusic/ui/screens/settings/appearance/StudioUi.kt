// StudioUi.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.mochyy.mochymusic.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.constants.AutoContrastKey
import com.mochyy.mochymusic.constants.BarShapeKey
import com.mochyy.mochymusic.constants.BarTextureKey
import com.mochyy.mochymusic.constants.GlassDensityKey
import com.mochyy.mochymusic.constants.BackdropPagesKey
import com.mochyy.mochymusic.constants.BackgroundDimKey
import com.mochyy.mochymusic.constants.PanelOpacityKey
import com.mochyy.mochymusic.constants.NavBarStyleKey
import com.mochyy.mochymusic.ui.theme.AppPage
import com.mochyy.mochymusic.constants.BackgroundModeKey
import com.mochyy.mochymusic.ui.theme.BackdropRuntime
import com.mochyy.mochymusic.utils.rememberPreference
import kotlin.math.roundToInt

/**
 * Cards for the studio.
 *
 * Reading order on every card is the same on purpose: what it is, what it is set to right now, what it does in one
 * line, a preview that moves while you drag, and which parts of the app it touches. The long explanation only
 * appears when the card is opened, so the page stays scannable.
 */

@Composable
internal fun StudioHeader(title: String, subtitle: String? = null) {
    Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 6.dp)) {
        Text(
            title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (subtitle != null) {
            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
internal fun StudioCard(
    title: String,
    value: String? = null,
    description: String? = null,
    scope: String? = null,
    preview: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            // the user's thickness and the automatic contrast decide this, not a fixed number, which is why the
            // card thickness setting used to do nothing at all on this very page
            .background(BackdropRuntime.panelFill(MaterialTheme.colorScheme.surfaceContainerHigh))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(16.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f)),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (value != null) {
                Text(
                    value,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (description != null) {
            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        content?.invoke()
        preview?.invoke()
        if (scope != null) {
            // which parts of the app this card touches, kept as the last line so the card reads top to bottom
            Text(
                scope,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
internal fun StudioSliderCard(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    description: String? = null,
    scope: String? = null,
    format: (Float) -> String = { "${(it * 100).roundToInt()}%" },
    onChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
) {
    var local by remember { mutableStateOf(value) }
    var dragging by remember { mutableStateOf(false) }
    val shown = if (dragging) local else value
    StudioCard(title = title, value = format(shown), description = description, scope = scope) {
        Slider(
            value = shown.coerceIn(range.start, range.endInclusive),
            onValueChange = {
                local = it
                dragging = true
                onChange(it)
            },
            onValueChangeFinished = {
                dragging = false
                onCommit(local)
            },
            valueRange = range,
        )
    }
}

@Composable
internal fun StudioSegmented(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BackdropRuntime.panelFill(MaterialTheme.colorScheme.surfaceContainerHighest))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { (id, label) ->
            val on = id.equals(selected, ignoreCase = true)
            val scale by animateFloatAsState(
                targetValue = if (on) 1f else 0.97f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                label = "segment",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .scale(scale)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (on) MaterialTheme.colorScheme.surfaceContainerHigh
                        else Color.Transparent,
                    )
                    .clickable { onSelect(id) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun StudioAccordion(
    title: String,
    description: String,
    initiallyOpen: Boolean = false,
    content: @Composable () -> Unit,
) {
    var open by remember { mutableStateOf(initiallyOpen) }
    StudioCard(
        title = title,
        description = description,
        onClick = { open = !open },
    ) {
        if (open) {
            Box(Modifier.padding(top = 6.dp)) { content() }
        }
    }
}

/** A short note that explains what a group of settings is for, without becoming a wall of text. */
@Composable
internal fun StudioHint(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Text("i", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** kept for the old studio page, which is no longer routed but still compiles */
@Composable
internal fun ReadabilityStudioSection() {
    val (mode) = rememberPreference(BackgroundModeKey, defaultValue = "NONE")
    StudioBackdropCards(mode)
}

/**
 * The cards that decide how much of a picture or gradient is allowed through, and how the bars sit over it.
 * Panel opacity shows for Gradient and Wallpaper; the page picker only for Wallpaper.
 */
@Composable
internal fun StudioBackdropCards(bgMode: String) {
    if (bgMode == "NONE") return
    val (panelOpacity, setPanelOpacity) = rememberPreference(PanelOpacityKey, defaultValue = 1f)
    val (pages, setPages) = rememberPreference(BackdropPagesKey, defaultValue = "all")
    val (navStyle, setNavStyle) = rememberPreference(NavBarStyleKey, defaultValue = "system")
    val (autoContrast, setAutoContrast) = rememberPreference(AutoContrastKey, defaultValue = true)
    val (barShape, setBarShape) = rememberPreference(BarShapeKey, defaultValue = "pill")
    val (barTexture, setBarTexture) = rememberPreference(BarTextureKey, defaultValue = "hair")
    // Patch 13: how thick the frosted glass sits; the bar's own frost reads this too
    val (glassDensity, setGlassDensity) = rememberPreference(GlassDensityKey, defaultValue = 1f)
    val uiContext = LocalContext.current

    fun togglePage(page: AppPage, on: Boolean) {
        val current = pages.split(',').map { it.trim() }.filter { it.isNotEmpty() && it != "all" }.toMutableSet()
        val key = page.name.lowercase()
        if (on) {
            current.add(key)
        } else {
            // at least one page must keep showing the background, so the last one cannot be switched off
            if (current.contains(key) && current.size <= 1) return
            current.remove(key)
        }
        setPages(if (current.isEmpty()) "none" else current.joinToString(","))
    }

    val customPages = pages.trim().lowercase() != "all"
    val pageStyle = pages.trim().lowercase()

    StudioHeader(
        stringResource(R.string.p10_readability_title),
        stringResource(R.string.p10_readability_desc),
    )

    StudioSliderCard(
        title = stringResource(R.string.p12_panel_opacity),
        value = panelOpacity,
        range = 0f..1f,
        description = stringResource(R.string.p10_panel_opacity_desc),
        scope = stringResource(R.string.p10_panel_opacity_scope),
        onChange = { setPanelOpacity(it) },
        onCommit = { setPanelOpacity(it) },
    )

    if (bgMode == "WALLPAPER") {
        StudioCard(
            title = stringResource(R.string.p12_wallpaper_show_on),
            description = stringResource(R.string.p10_wallpaper_pages_desc),
            scope = stringResource(R.string.p10_wallpaper_pages_scope),
        ) {
            StudioSegmented(
                options = listOf("all" to stringResource(R.string.p10_all_pages), "custom" to stringResource(R.string.p10_pick_pages)),
                selected = if (customPages) "custom" else "all",
                onSelect = { setPages(if (it == "all") "all" else "home,search,library,settings") },
            )
            if (customPages) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        AppPage.HOME to stringResource(R.string.p10_page_home),
                        AppPage.SEARCH to stringResource(R.string.p10_page_search),
                        AppPage.LIBRARY to stringResource(R.string.p10_page_library),
                        AppPage.SETTINGS to stringResource(R.string.p10_page_settings),
                    ).forEach { (page, label) ->
                        val on = pageStyle.split(',').contains(page.name.lowercase())
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (on) MaterialTheme.colorScheme.primaryContainer
                                    else BackdropRuntime.panelFill(MaterialTheme.colorScheme.surfaceContainerHighest),
                                )
                                .clickable { togglePage(page, !on) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                fontSize = 11.sp,
                                color = if (on) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    StudioCard(
        title = stringResource(R.string.p10_bottombar_title),
        description = stringResource(R.string.p10_bottombar_desc),
        scope = stringResource(R.string.p10_bottombar_scope),
    ) {
        val systemSelected = navStyle != "glass" && navStyle != "solid" && navStyle != "gradient" && navStyle != "backdrop"
        StudioSegmented(
            options = listOf("system" to stringResource(R.string.p10_bottombar_system), "custom" to stringResource(R.string.p10_bottombar_other)),
            selected = if (systemSelected) "system" else "custom",
            onSelect = { picked ->
                if (picked == "system") {
                    setNavStyle("system")
                } else if (systemSelected) {
                    setNavStyle("solid")
                }
            },
        )
        if (!systemSelected) {
            Column(Modifier.padding(top = 8.dp)) {
                StudioSegmented(
                    options = listOf(
                        "glass" to stringResource(R.string.p10_bottombar_glass),
                        "solid" to stringResource(R.string.p10_bottombar_solid),
                        "gradient" to stringResource(R.string.p10_bottombar_gradient),
                        "backdrop" to stringResource(R.string.p10_bottombar_wallpaper),
                    ),
                    selected = navStyle,
                    onSelect = { picked ->
                        setNavStyle(picked)
                        if (picked == "glass") {
                            android.widget.Toast.makeText(
                                uiContext,
                                uiContext.getString(R.string.p10_glass_notice),
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
                Text(
                    stringResource(
                        when (navStyle) {
                            "glass" -> R.string.p10_bottombar_glass_desc
                            "solid" -> R.string.p10_bottombar_solid_desc
                            "gradient" -> R.string.p10_bottombar_gradient_desc
                            else -> R.string.p10_bottombar_wallpaper_desc
                        },
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                )
                // Patch 12: the outline of the bar and the edge of its glass, independent of which style it is
                Text(
                    stringResource(R.string.p12_bar_shape),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 12.dp, start = 2.dp, bottom = 6.dp),
                )
                StudioSegmented(
                    options = listOf(
                        "pill" to stringResource(R.string.p12_bar_shape_pill),
                        "slab" to stringResource(R.string.p12_bar_shape_slab),
                        "box" to stringResource(R.string.p12_bar_shape_box),
                    ),
                    selected = barShape,
                    onSelect = { setBarShape(it) },
                )
                Text(
                    stringResource(R.string.p12_bar_texture),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 12.dp, start = 2.dp, bottom = 6.dp),
                )
                StudioSegmented(
                    options = listOf(
                        "hair" to stringResource(R.string.p12_bar_texture_hair),
                        "gloss" to stringResource(R.string.p12_bar_texture_gloss),
                        "satin" to stringResource(R.string.p12_bar_texture_satin),
                    ),
                    selected = barTexture,
                    onSelect = { setBarTexture(it) },
                )
            }
        }
    }

    // Patch 13: only the Kaca style has a frost to thin out, so the slider lives here, under the style card
    if (navStyle == "glass") {
        StudioSliderCard(
            title = stringResource(R.string.p13_glass_density),
            value = glassDensity,
            range = 0.35f..1f,
            description = stringResource(R.string.p13_glass_density_desc),
            scope = stringResource(R.string.p13_glass_density_scope),
            onChange = { setGlassDensity(it) },
            onCommit = { setGlassDensity(it) },
        )
    }

    // Patch 12: which part of the picture each bar shows, coordinated by default, or picked bar by bar
    WallpaperBarsCard(navStyle)

    StudioSwitchCard(
        title = stringResource(R.string.p12_auto_contrast),
        on = autoContrast,
        description = stringResource(R.string.p10_autocontrast_desc),
        scope = stringResource(R.string.p10_autocontrast_scope),
        onToggle = { setAutoContrast(!autoContrast) },
    )
}

/**
 * A two state card. The value is a filled pill instead of plain text, because "Aktif" and "Mati" in the same grey
 * looked identical at a glance and people could not tell whether they had pressed it.
 */
@Composable
internal fun StudioSwitchCard(
    title: String,
    on: Boolean,
    description: String? = null,
    scope: String? = null,
    onToggle: () -> Unit,
) {
    val trackWidth by animateFloatAsState(
        targetValue = if (on) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "switch",
    )
    StudioCard(
        title = title,
        description = description,
        scope = scope,
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier
                .padding(top = 4.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (on) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (on) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    ),
            )
            Text(
                text = if (on) "Aktif" else "Mati",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (on) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Box(Modifier.fillMaxWidth().height(3.dp).padding(top = 6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(trackWidth)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent),
            )
        }
    }
}

/** Undo, redo and the way back to Mochy's own look, as one row of plain buttons. */
@Composable
internal fun StudioStepButtons(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(enabled = canUndo, onClick = onUndo) { Text(stringResource(R.string.p12_studio_undo)) }
        TextButton(enabled = canRedo, onClick = onRedo) { Text(stringResource(R.string.p12_studio_redo)) }
        TextButton(enabled = true, onClick = onReset) { Text(stringResource(R.string.p12_studio_reset_mochy)) }
    }
}
