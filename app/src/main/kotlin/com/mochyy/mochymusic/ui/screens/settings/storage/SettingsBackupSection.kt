// SettingsBackupSection.kt

package com.mochyy.mochymusic.ui.screens.settings.storage

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.importer.transfer.SettingsBackup
import kotlinx.coroutines.launch

// settings on their own in a small file, with a choice of what to restore: sits with the export and import of all user data in "moving to a new phone"
@Composable
internal fun SettingsOnlyButtons() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<SettingsBackup.Preview?>(null) }
    var chosen by remember { mutableStateOf<Set<SettingsBackup.Group>>(emptySet()) }

    val exported = stringResource(R.string.settings_backup_export_done)
    val applied = stringResource(R.string.settings_backup_applied)

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            status = SettingsBackup.export(context, uri).fold({ exported }, { it.message ?: "Failed" })
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            SettingsBackup.read(context, uri)
                .onSuccess { found ->
                    preview = found
                    chosen = found.counts.keys
                    status = null
                }
                .onFailure { status = it.message ?: "Failed" }
        }
    }

    StorageActionButton(
        label = stringResource(R.string.settings_backup_export),
        detail = status,
        onClick = { exportPicker.launch("mochy-settings.json") },
    )
    StorageActionButton(
        label = stringResource(R.string.settings_backup_import),
        onClick = { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
    )

    preview?.let { found ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(stringResource(R.string.settings_backup_import_title)) },
            text = {
                Column {
                    SettingsBackup.Group.entries.filter { it in found.counts }.forEach { group ->
                        val label = stringResource(
                            when (group) {
                                SettingsBackup.Group.Audio -> R.string.settings_backup_group_audio
                                SettingsBackup.Group.Downloads -> R.string.settings_backup_group_downloads
                                SettingsBackup.Group.Lyrics -> R.string.settings_backup_group_lyrics
                                SettingsBackup.Group.Other -> R.string.settings_backup_group_other
                            },
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { chosen = if (group in chosen) chosen - group else chosen + group },
                        ) {
                            Checkbox(
                                checked = group in chosen,
                                onCheckedChange = { chosen = if (it) chosen + group else chosen - group },
                            )
                            Text("$label (${found.counts[group] ?: 0})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = chosen.isNotEmpty(),
                    onClick = {
                        val toApply = chosen
                        preview = null
                        scope.launch {
                            status = SettingsBackup.apply(context, found, toApply)
                                .fold({ String.format(applied, it) }, { it.message ?: "Failed" })
                        }
                    },
                ) { Text(stringResource(R.string.settings_backup_import_apply)) }
            },
            dismissButton = {
                TextButton(onClick = { preview = null }) { Text(stringResource(R.string.settings_backup_cancel)) }
            },
        )
    }
}
