// WidgetLookSettings.kt
// F7 — the "Widget" section in Pengaturan → Penyesuaian: live preview, the three styles with
// their sub-options, the ready presets and the advanced knobs.

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.widget.WidgetLookConfig
import com.mochyy.mochymusic.widget.WidgetLookPreset
import com.mochyy.mochymusic.widget.WidgetLookRenderer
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.w_section_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp),
        )

        // preview langsung: the whole look as one picture, redrawn on every knob
        Text(stringResource(R.string.w_preview), style = MaterialTheme.typography.labelMedium)
        val bitmap = remember(config) { WidgetLookRenderer().preview(512, 290, config) }
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(512f / 290f),
        )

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

        // atur lanjut
        Text(stringResource(R.string.w_advanced), style = MaterialTheme.typography.labelMedium)
        Text(stringResource(R.string.w_lightness), style = MaterialTheme.typography.bodySmall)
        Slider(
            value = config.lightness.toFloat(),
            onValueChange = { update(config.copy(lightness = it.toInt())) },
            valueRange = 0f..100f,
        )
        LookSwitch(stringResource(R.string.w_capsule), config.capsule) { update(config.copy(capsule = it)) }
        LookSwitch(stringResource(R.string.w_card), config.card) { update(config.copy(card = it)) }
        LookSwitch(stringResource(R.string.w_cover), config.cover) { update(config.copy(cover = it)) }
    }
}

@Composable
private fun LookChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun LookSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
