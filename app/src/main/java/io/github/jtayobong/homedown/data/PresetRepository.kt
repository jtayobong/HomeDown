package io.github.jtayobong.homedown.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * Saves the user's presets, one JSON entry per preset. An entry that can't be read (for example
 * after downgrading the app) is left out of [presets] but stays on disk, and doesn't affect others.
 */
class PresetRepository(private val dataStore: DataStore<Preferences>) {
    val presets: Flow<List<Preset>> = dataStore.data
        .map { preferences ->
            preferences.asMap()
                .filterKeys { it.name.startsWith(KEY_PREFIX) }
                .values
                .mapNotNull { (it as? String)?.let(::decode) }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, Preset::name).thenBy(Preset::id))
        }
        .distinctUntilChanged()

    /** Adds [preset], or replaces the saved preset with the same id. */
    suspend fun save(preset: Preset) = saveAll(listOf(preset))

    /** Saves all of [presets], or none if it fails. */
    suspend fun saveAll(presets: List<Preset>) {
        dataStore.edit { preferences ->
            presets.forEach { preferences[key(it.id)] = json.encodeToString(Preset.serializer(), it) }
        }
    }

    suspend fun delete(id: String) {
        dataStore.edit { it.remove(key(id)) }
    }

    private fun decode(raw: String): Preset? = try {
        json.decodeFromString(Preset.serializer(), raw)
    } catch (_: IllegalArgumentException) {
        // Malformed JSON, or values the models reject.
        null
    }

    companion object {
        private const val KEY_PREFIX = "preset_"
        private val json = Json { ignoreUnknownKeys = true }

        private fun key(id: String) = stringPreferencesKey(KEY_PREFIX + id)

        fun create(context: Context) = PresetRepository(context.applicationContext.presetDataStore)
    }
}

private val Context.presetDataStore by preferencesDataStore(
    name = "presets",
    // Without this, a damaged file would crash the app on every launch.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
