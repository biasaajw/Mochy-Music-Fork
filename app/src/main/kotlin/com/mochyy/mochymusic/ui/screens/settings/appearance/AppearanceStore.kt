// AppearanceStore.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// a saved look: the values of the tokens it changes
internal data class Profile(val id: String, val name: String, val base: String?, val values: Map<String, String>, val updated: Long)

internal data class ProfilesState(val profiles: List<Profile> = emptyList(), val active: String? = null)

// a file that was read and checked but not applied yet
internal class ImportPreview(val name: String, val base: String?, val values: Map<String, String>, val ignored: Int)

/**
 * Where the studio keeps things: profiles as one json text, and a backup of the look the page was opened with so changes can be
 * thrown away, even after the app was closed halfway. DataStore writes are atomic, so a profile never half saves.
 */
internal object AppearanceStore {
    const val Format = "mochy-appearance"
    const val Schema = 1
    private const val MaxFileChars = 256_000
    private const val MaxTokens = 300
    private val ProfilesKey = stringPreferencesKey("appearanceStudioProfiles")
    private val BackupKey = stringPreferencesKey("appearanceStudioBackup")

    fun snapshot(prefs: Preferences): Map<String, String> = AppearanceTokens.all.associate { it.id to AppearanceTokens.read(prefs, it) }

    suspend fun snapshot(context: Context): Map<String, String> = snapshot(context.dataStore.data.first())

    suspend fun read(context: Context, token: Token): String = AppearanceTokens.read(context.dataStore.data.first(), token)

    /** writes what the tokens can take and returns what was actually written, id to value */
    suspend fun write(context: Context, values: Map<String, String>): Map<String, String> {
        val written = LinkedHashMap<String, String>()
        context.dataStore.edit { prefs ->
            written.clear()
            for ((id, raw) in values) {
                val token = AppearanceTokens.byId[id] ?: continue
                val value = AppearanceTokens.normalise(token, raw) ?: continue
                if (AppearanceTokens.write(prefs, token, value)) written[id] = value
            }
        }
        return written
    }

    private fun readValues(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (id in obj.keys()) {
            val token = AppearanceTokens.byId[id] ?: continue
            val value = AppearanceTokens.normalise(token, obj.optString(id)) ?: continue
            out[id] = value
        }
        return out
    }

    suspend fun loadProfiles(context: Context): ProfilesState = withContext(Dispatchers.IO) {
        val text = context.dataStore.data.first()[ProfilesKey] ?: return@withContext ProfilesState()
        // a damaged list is the same as none, the app and the look in use are untouched
        runCatching {
            val root = JSONObject(text)
            val array = root.optJSONArray("profiles") ?: JSONArray()
            val list = (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Profile(
                    id = id,
                    name = item.optString("name").ifBlank { "Profile" }.take(60),
                    base = item.optString("base").takeIf { it.isNotBlank() },
                    values = readValues(item.optJSONObject("values")),
                    updated = item.optLong("updated"),
                )
            }
            ProfilesState(list, root.optString("active").takeIf { active -> list.any { it.id == active } })
        }.getOrDefault(ProfilesState())
    }

    suspend fun saveProfiles(context: Context, state: ProfilesState) {
        val array = JSONArray()
        state.profiles.forEach { profile ->
            array.put(
                JSONObject()
                    .put("id", profile.id)
                    .put("name", profile.name)
                    .put("base", profile.base ?: "")
                    .put("updated", profile.updated)
                    .put("values", JSONObject(profile.values)),
            )
        }
        val root = JSONObject().put("active", state.active ?: "").put("profiles", array)
        context.dataStore.edit { it[ProfilesKey] = root.toString() }
    }

    suspend fun saveBackup(context: Context, values: Map<String, String>) {
        context.dataStore.edit { it[BackupKey] = JSONObject(values).toString() }
    }

    suspend fun loadBackup(context: Context): Map<String, String>? {
        val text = context.dataStore.data.first()[BackupKey] ?: return null
        return runCatching { readValues(JSONObject(text)) }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun toJson(profile: Profile): String = JSONObject()
        .put("format", Format)
        .put("schemaVersion", Schema)
        .put("profile", JSONObject().put("id", profile.id).put("name", profile.name).put("basePreset", profile.base ?: ""))
        .put("tokens", JSONObject(profile.values))
        .toString(2)

    suspend fun export(context: Context, uri: Uri, profile: Profile): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not write the file")
            out.use { it.write(toJson(profile).toByteArray(Charsets.UTF_8)) }
        }
    }

    /** reads and checks an appearance file; it is data only, nothing in it is ever run, and what the app does not know is left out */
    suspend fun read(context: Context, uri: Uri): Result<ImportPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                // read one character past the limit so a huge file is turned away without loading all of it
                stream.bufferedReader(Charsets.UTF_8).let { reader ->
                    val buffer = CharArray(MaxFileChars + 1)
                    val count = reader.read(buffer)
                    if (count > MaxFileChars) error("The file is too large")
                    if (count <= 0) "" else String(buffer, 0, count)
                }
            } ?: error("Could not open the file")
            parse(text)
        }
    }

    fun parse(text: String): ImportPreview {
        val root = JSONObject(text)
        require(root.optString("format") == Format) { "This is not a Mochy appearance file" }
        require(root.optInt("schemaVersion", 0) in 1..Schema) { "This file is from a newer Mochy, update the app first" }
        val tokens = root.optJSONObject("tokens") ?: error("The file has no settings in it")
        val values = LinkedHashMap<String, String>()
        var ignored = (tokens.length() - MaxTokens).coerceAtLeast(0)
        for (id in tokens.keys().asSequence().take(MaxTokens)) {
            val token = AppearanceTokens.byId[id]
            val value = token?.let { AppearanceTokens.normalise(it, tokens.optString(id)) }
            if (value != null) values[id] = value else ignored++
        }
        require(values.isNotEmpty()) { "Nothing in the file can be applied" }
        val profile = root.optJSONObject("profile")
        return ImportPreview(
            name = profile?.optString("name").orEmpty().ifBlank { "Imported look" }.take(60),
            base = profile?.optString("basePreset")?.takeIf { it.isNotBlank() },
            values = values,
            ignored = ignored,
        )
    }
}
