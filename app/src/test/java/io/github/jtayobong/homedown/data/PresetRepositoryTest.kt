package io.github.jtayobong.homedown.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PresetRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "test.preferences_pb") }

    @Test
    fun `every kind of tuning survives a restart`() = runTest {
        val saved = (BuiltInPreset.entries.map { it.tuning } + listOf(
            HomeGestureTuning.Simple(70),
            (BuiltInPreset.APP_OPEN_STARTING_POINT.tuning as AppOpenTuning.Advanced)
                .copy(homeMotion = HomeMotion.VerticalMove(90)),
        )).mapIndexed { i, tuning -> Preset("Preset $i", tuning) }

        withStore { store -> PresetRepository(store).let { repo -> saved.forEach { repo.save(it) } } }

        withStore { assertEquals(saved, PresetRepository(it).presets.first()) }
    }

    @Test
    fun `saving the same id replaces and deleting removes`() = runTest {
        withStore { store ->
            val repository = PresetRepository(store)
            val first = Preset("Zippy", HomeGestureTuning.Simple(90))
            val second = Preset("calm", HomeGestureTuning.Simple(10))
            repository.save(first)
            repository.save(second)
            assertEquals(listOf(second, first), repository.presets.first())

            val renamed = first.copy(name = "Brisk")
            repository.save(renamed)
            assertEquals(listOf(renamed, second), repository.presets.first())

            repository.delete(second.id)
            assertEquals(listOf(renamed), repository.presets.first())
        }
    }

    @Test
    fun `unreadable presets are skipped but kept on disk`() = runTest {
        withStore { store ->
            val bad = mapOf(
                "preset_broken" to "{not json",
                "preset_newer" to """{"name":"New","tuning":{"type":"from_the_future"},"id":"newer"}""",
                "preset_range" to """{"name":"Far","tuning":{"type":"home_gesture_simple","speed":500},"id":"range"}""",
            )
            store.edit { prefs -> bad.forEach { (key, value) -> prefs[stringPreferencesKey(key)] = value } }
            val repository = PresetRepository(store)
            val good = Preset("Good", HomeGestureTuning.Simple(50))
            repository.save(good)

            assertEquals(listOf(good), repository.presets.first())
            val stored = store.data.first()
            bad.forEach { (key, value) -> assertEquals(value, stored[stringPreferencesKey(key)]) }
        }
    }

    /** If this fails, presets saved by released versions can no longer be read. */
    @Test
    fun `reads the saved format`() = runTest {
        withStore { store ->
            val json = """
                {"name":"Mine","id":"abc","tuning":{"type":"app_open_advanced",
                "sliders":{"WINDOW_POSITION_DURATION":65,"WINDOW_ALPHA_DURATION":25,"ICON_ALPHA_START":2,
                "ICON_ALPHA_END":15,"WALLPAPER_SCALE":130,"WALLPAPER_DURATION":80,"HOME_DURATION":80},
                "homeMotion":{"type":"scale","value":85},
                "curves":{"WINDOW_POSITION":{"x1":20,"y1":94,"x2":5,"y2":100},
                "WINDOW_ALPHA":{"x1":0,"y1":100,"x2":0,"y2":100},
                "ICON_ALPHA":{"x1":0,"y1":80,"x2":0,"y2":100},
                "CORNER_RADIUS":{"x1":94,"y1":0,"x2":78,"y2":62},
                "WALLPAPER":{"x1":5,"y1":30,"x2":0,"y2":100},
                "HOME":{"x1":40,"y1":0,"x2":0,"y2":100}}}}
            """.trimIndent()
            store.edit { it[stringPreferencesKey("preset_abc")] = json }
            assertEquals(
                listOf(Preset("Mine", BuiltInPreset.APP_OPEN_STARTING_POINT.tuning, "abc")),
                PresetRepository(store).presets.first(),
            )
        }
    }

    /** Same purpose as above, for Home gesture presets. */
    @Test
    fun `reads the saved format of home gesture presets`() = runTest {
        val advanced = BuiltInPreset.HOME_GESTURE_STARTING_POINT.tuning as HomeGestureTuning.Advanced
        val cases = mapOf(
            """{"type":"home_gesture_style","style":"SWEET"}""" to BuiltInPreset.SWEET.tuning,
            """{"type":"home_gesture_simple","speed":70}""" to HomeGestureTuning.Simple(70),
            """
                {"type":"home_gesture_advanced",
                "sliders":{"ICON_MOVE_DAMPING_X":82,"ICON_MOVE_DAMPING_Y":82,"ICON_MOVE_STIFFNESS_X":140,
                "ICON_MOVE_STIFFNESS_Y":140,"ICON_MOVE_FRICTION":50,"ICON_SCALE_DAMPING":96,
                "ICON_SCALE_STIFFNESS":260,"ICON_TRACKING_POSITION":50,"WALLPAPER_SCALE":130,
                "WALLPAPER_DURATION":120,"HOME_DURATION":70},
                "homeMotion":{"type":"vertical_move","value":90},
                "curves":{"ICON_SCALE":{"x1":0,"y1":0,"x2":90,"y2":100},
                "WINDOW_ALPHA":{"x1":100,"y1":0,"x2":82,"y2":100},
                "WALLPAPER":{"x1":5,"y1":30,"x2":0,"y2":99},
                "HOME":{"x1":30,"y1":90,"x2":50,"y2":100}}}
            """.trimIndent() to advanced.copy(homeMotion = HomeMotion.VerticalMove(90)),
        )
        withStore { store ->
            cases.forEach { (json, expected) ->
                store.edit {
                    it[stringPreferencesKey("preset_x")] = """{"name":"Mine","id":"x","tuning":$json}"""
                }
                assertEquals(listOf(Preset("Mine", expected, "x")), PresetRepository(store).presets.first())
            }
        }
    }

    /** Opens the file, then fully closes it so it can be opened again. */
    private suspend fun withStore(block: suspend (DataStore<Preferences>) -> Unit) {
        val job = Job()
        try {
            block(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file })
        } finally {
            job.cancelAndJoin()
        }
    }
}
