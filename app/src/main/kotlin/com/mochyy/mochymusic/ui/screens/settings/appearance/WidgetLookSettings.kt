// WidgetLookSettings.kt
// F7 — the "Widget" section in Pengaturan → Penyesuaian: live preview, the three styles with
// their sub-options, the ready presets and the advanced knobs.

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.widget.WidgetLookConfig
import com.mochyy.mochymusic.widget.WidgetLookPreset
import com.mochyy.mochymusic.widget.WidgetLookStore
import com.mochyy.mochymusic.widget.WidgetLookStyle
import kotlinx.coroutines.launch

@Composable
fun WidgetLookSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by context.dataStore.data.collectAsState(initial = null)
    // null until the store's first read lands; the defaults draw the same look it would save
    val config = remember(prefs) { prefs?.let { WidgetLookStore.lookSync(it) } ?: WidgetLookConfig.DEFAULT }
    val update: (WidgetLookConfig) -> Unit = { next ->
        scope.launch { WidgetLookStore.save(context, next) }
    }
    var open by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // the same folding header as the other groups on this page
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .clickable { open = !open }
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(painterResource(R.drawable.graphic_eq), contentDescription = null, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.w_section_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.w_card_subtitle), style = MaterialTheme.typography.bodySmall)
            }
            Text(if (open) "▴" else "▾", style = MaterialTheme.typography.titleLarge)
        }
        if (!open) return@Column

        WidgetGroup(stringResource(R.string.w_preview)) { WidgetLivePreview(config) }

        WidgetGroup(stringResource(R.string.w_group_look)) {
        // gaya
        Text(stringResource(R.string.w_style), style = MaterialTheme.typography.labelMedium)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WidgetLookStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.style == style,
                    onClick = { update(config.copy(style = style)) },
                    label = {
                        Text(
                            stringResource(
                                when (style) {
                                    WidgetLookStyle.PLAIN -> R.string.w_style_plain
                                    WidgetLookStyle.GLASS -> R.string.w_style_glass
                                    WidgetLookStyle.COLOR -> R.string.w_style_color
                                }
                            )
                        )
                    },
                )
            }
        }
        when (config.style) {
            WidgetLookStyle.PLAIN -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LookChip(config.plainBlack, stringResource(R.string.w_plain_black)) { update(config.copy(plainBlack = true)) }
                LookChip(!config.plainBlack, stringResource(R.string.w_plain_auto)) { update(config.copy(plainBlack = false)) }
            }
            WidgetLookStyle.GLASS -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LookChip(!config.glassClear, stringResource(R.string.w_glass_blur)) { update(config.copy(glassClear = false)) }
                LookChip(config.glassClear, stringResource(R.string.w_glass_clear)) { update(config.copy(glassClear = true)) }
            }
            WidgetLookStyle.COLOR -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LookChip(config.useCoverColor, stringResource(R.string.w_color_cover)) { update(config.copy(useCoverColor = true)) }
                LookChip(!config.useCoverColor, stringResource(R.string.w_color_gradient)) { update(config.copy(useCoverColor = false)) }
            }
        }

        // preset siap pakai
        Text(stringResource(R.string.w_presets), style = MaterialTheme.typography.labelMedium)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WidgetLookPreset.entries.forEach { preset ->
                LookChip(
                    config.preset == preset,
                    stringResource(
                        when (preset) {
                            WidgetLookPreset.MALAM -> R.string.w_preset_malam
                            WidgetLookPreset.SIANG -> R.string.w_preset_siang
                            WidgetLookPreset.EMBUN -> R.string.w_preset_embun
                            WidgetLookPreset.KRISTAL -> R.string.w_preset_kristal
                            WidgetLookPreset.SENJA -> R.string.w_preset_senja
                        }
                    ),
                ) { update(config.copy(preset = preset, style = WidgetLookStyle.COLOR, useCoverColor = false)) }
            }
        }

        }

        WidgetGroup(stringResource(R.string.w_background_brightness)) {
            Slider(
                value = config.lightness.toFloat(),
                onValueChange = { update(config.copy(lightness = it.toInt())) },
                valueRange = 0f..100f,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.w_brightness_dark), style = MaterialTheme.typography.labelSmall)
                Text(stringResource(R.string.w_brightness_normal), style = MaterialTheme.typography.labelSmall)
                Text(stringResource(R.string.w_brightness_light), style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = { update(config.copy(lightness = 50)) }, enabled = config.lightness != 50) {
                Text(stringResource(R.string.w_brightness_reset))
            }
        }

        WidgetGroup(stringResource(R.string.w_group_content)) {
            LookSwitch(R.string.w_show_lyric, R.string.w_show_lyric_desc, config.lyric) { update(config.copy(lyric = it)) }
            LookSwitch(R.string.w_show_next, R.string.w_show_next_desc, config.nextLine) { update(config.copy(nextLine = it)) }
            LookSwitch(R.string.w_show_progress, R.string.w_show_progress_desc, config.progress) { update(config.copy(progress = it)) }
            LookSwitch(R.string.w_show_like, R.string.w_show_like_desc, config.like) { update(config.copy(like = it)) }
            LookSwitch(R.string.w_cover, R.string.w_cover_desc, config.cover) { update(config.copy(cover = it)) }
            Text(stringResource(R.string.w_text_size), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(R.string.w_text_small, R.string.w_brightness_normal, R.string.w_text_large).forEachIndexed { size, label ->
                    LookChip(config.textSize == size, stringResource(label)) { update(config.copy(textSize = size)) }
                }
            }
        }
    }
}

@Composable
private fun WidgetGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@Composable
private fun LookChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun LookSwitch(title: Int, description: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(description), style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
