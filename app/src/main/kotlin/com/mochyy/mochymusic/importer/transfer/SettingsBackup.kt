// SettingsBackup.kt

package com.mochyy.mochymusic.importer.transfer

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Settings on their own in one small json file, no library and no songs: export them before a reinstall, bring them
 * back later and pick which groups to restore. Logins and api keys never go in (TransferArchive.LoginKeys), and a
 * file from a newer format is refused instead of half-read.
 */
object SettingsBackup {
    const val FormatVersion = 1

    enum class Group { Audio, Downloads, Lyrics, Other }

    /** a file that was read and checked but not applied yet: what is in it, group by group */
    class Preview(val settings: JSONObject, val appVersion: String, val counts: Map<Group, Int>)

    private val SecretWords = listOf("token", "apikey", "api_key", "secret", "password", "cookie")

    private fun isSecret(name: String): Boolean = name.lowercase().let { lower -> SecretWords.any { it in lower } }

    fun groupOf(name: String): Group {
        val n = name.lowercase()
        return when {
            "lyric" in n || "romaniz" in n || "translat" in n -> Group.Lyrics
            "download" in n || "storage" in n || "export" in n || "cache" in n -> Group.Downloads
            "audio" in n || "quality" in n || "equalizer" in n || "reverb" in n || "crossfade" in n ||
                "duck" in n || "bass" in n || "usb" in n || "volume" in n || "provider" in n || "mix" in n -> Group.Audio
            else -> Group.Other
        }
    }

    suspend fun export(context: Context, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val all = TransferArchive.preferencesToJson(context.dataStore.data.first(), skip = TransferArchive.LoginKeys)
            val settings = JSONObject()
            for (name in all.keys()) if (!isSecret(name)) settings.put(name, all.get(name))
            val root = JSONObject()
                .put("format", FormatVersion)
                .put("app", BuildConfig.VERSION_NAME)
                .put("settings", settings)
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not write the file")
            out.use { it.write(root.toString(2).toByteArray(Charsets.UTF_8)) }
        }
    }

    suspend fun read(context: Context, uri: Uri): Result<Preview> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: error("Could not open the file")
            val root = JSONObject(text)
            val format = root.optInt("format", 0)
            if (format < 1) error("This is not a Mochy settings file")
            if (format > FormatVersion) error("This file is from a newer Mochy, update the app first")
            val settings = root.optJSONObject("settings") ?: error("The file has no settings in it")
            val counts = HashMap<Group, Int>()
            for (name in settings.keys()) {
                if (isSecret(name) || name in TransferArchive.LoginKeys) continue
                val group = groupOf(name)
                counts[group] = (counts[group] ?: 0) + 1
            }
            if (counts.isEmpty()) error("The file has no settings in it")
            Preview(settings, root.optString("app"), counts)
        }
    }

    /** puts the chosen groups back; returns how many settings were applied */
    suspend fun apply(context: Context, preview: Preview, groups: Set<Group>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val chosen = JSONObject()
            var applied = 0
            for (name in preview.settings.keys()) {
                if (isSecret(name) || name in TransferArchive.LoginKeys || groupOf(name) !in groups) continue
                chosen.put(name, preview.settings.get(name))
                applied++
            }
            context.dataStore.edit { TransferArchive.jsonIntoPreferences(chosen, it) }
            applied
        }
    }
}
