// LanguagePicker.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.SYSTEM_DEFAULT
import com.mochyy.mochymusic.i18n.AppLanguage
import com.mochyy.mochymusic.i18n.activityOrNull
import kotlinx.coroutines.launch

/**
 * The app language, reachable from the settings themselves instead of only from the phone's own settings.
 *
 * Indonesian is listed first because it is the one the app is being completed in, and the device option stays at the
 * top so nobody has to guess what the default is.
 */
// Patch 13: the rows and the dialog are read from the language files with everything else, so the picker no longer
// shows Indonesian to someone whose app is in English
@Composable
private fun languageChoices(): List<Triple<String, String, String>> = listOf(
    Triple(
        SYSTEM_DEFAULT,
        stringResource(R.string.p13_language_follow_device),
        stringResource(R.string.p13_language_follow_device_short),
    ),
    Triple("in", "Bahasa Indonesia", "Indonesia"),
    Triple("en", "English", "Inggris"),
    Triple("es", "Español", "Spanyol"),
    Triple("pt-BR", "Português (Brasil)", "Portugis"),
    Triple("fr", "Français", "Prancis"),
    Triple("de", "Deutsch", "Jerman"),
    Triple("ru", "Русский", "Rusia"),
    Triple("ar", "العربية", "Arab"),
    Triple("hi", "हिन्दी", "Hindi"),
    Triple("ja", "日本語", "Jepang"),
    Triple("ko", "한국어", "Korea"),
    Triple("zh-CN", "简体中文", "Mandarin"),
    Triple("tr", "Türkçe", "Turki"),
    Triple("vi", "Tiếng Việt", "Vietnam"),
    Triple("th", "ไทย", "Thailand"),
    Triple("fil", "Filipino", "Filipino"),
)

@Composable
internal fun LanguagePickerRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val currentTag = remember { AppLanguage.selection(context) }
    val choices = languageChoices()
    val currentLabel = choices.firstOrNull { it.first == currentTag }?.second
        ?: choices.first().second

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
                .clickable { open = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.p13_language_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    stringResource(R.string.p13_language_desc),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            Text(
                currentLabel,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (!open) return

    val filtered = choices.filter { choice ->
        query.isBlank() ||
            choice.second.contains(query, ignoreCase = true) ||
            choice.third.contains(query, ignoreCase = true) ||
            choice.first.contains(query, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.p13_language_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.app_language_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(filtered) { choice ->
                        val active = choice.first == currentTag
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface,
                                )
                                .clickable {
                                    open = false
                                    val activity = context.activityOrNull() ?: return@clickable
                                    scope.launch { AppLanguage.select(activity, choice.first) }
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                        ) {
                            Text(
                                choice.second,
                                fontSize = 14.sp,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.close)) } },
    )
}
