package io.github.jtayobong.homedown.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetXmlTest {
    private val appOpen = BuiltInPreset.APP_OPEN_STARTING_POINT.tuning as AppOpenTuning.Advanced

    private fun read(xml: String) = PresetXml.read(xml) as PresetXml.Result.Presets
    private fun file(content: String, version: String = "1") =
        "<homedown-presets version=\"$version\">$content</homedown-presets>"

    private fun simple(name: String, speed: String) =
        "<preset name=\"$name\"><home-gesture-simple speed=\"$speed\" /></preset>"

    @Test
    fun `every kind of tuning survives a round trip`() {
        val tunings = BuiltInPreset.entries.map { it.tuning } +
            listOf(HomeGestureTuning.Simple(70), appOpen.copy(homeMotion = HomeMotion.VerticalMove(250)))
        val presets = tunings.mapIndexed { i, tuning -> Preset("Preset $i", tuning) }
        val result = read(PresetXml.write(presets))
        assertEquals(presets.map { it.name to it.tuning }, result.presets.map { it.name to it.tuning })
        assertEquals(0, result.unreadable)
        assertTrue(result.presets.none { new -> presets.any { it.id == new.id } })
    }

    @Test
    fun `names with special characters survive`() {
        listOf("A & B <c> \"d\" 'e'", "Schnell 🚀 très", "家").forEach { name ->
            val xml = PresetXml.write(listOf(Preset(name, HomeGestureTuning.Simple(1))))
            assertEquals(name, read(xml).presets.single().name)
        }
        val xml = PresetXml.write(listOf(Preset("a\u0001b", HomeGestureTuning.Simple(1))))
        assertEquals("ab", read(xml).presets.single().name)
    }

    // Files people have already exported must stay readable.
    @Test
    fun `file format stays the same`() {
        val expected = """
            <?xml version="1.0" encoding="UTF-8"?>
            <homedown-presets version="1">
              <preset name="Mine">
                <app-open-advanced>
                  <slider name="WINDOW_POSITION_DURATION" value="65" />
                  <slider name="WINDOW_ALPHA_DURATION" value="25" />
                  <slider name="ICON_ALPHA_START" value="2" />
                  <slider name="ICON_ALPHA_END" value="15" />
                  <slider name="WALLPAPER_SCALE" value="130" />
                  <slider name="WALLPAPER_DURATION" value="80" />
                  <slider name="HOME_DURATION" value="80" />
                  <home-scale value="85" />
                  <curve name="WINDOW_POSITION" x1="20" y1="94" x2="5" y2="100" />
                  <curve name="WINDOW_ALPHA" x1="0" y1="100" x2="0" y2="100" />
                  <curve name="ICON_ALPHA" x1="0" y1="80" x2="0" y2="100" />
                  <curve name="CORNER_RADIUS" x1="94" y1="0" x2="78" y2="62" />
                  <curve name="WALLPAPER" x1="5" y1="30" x2="0" y2="100" />
                  <curve name="HOME" x1="40" y1="0" x2="0" y2="100" />
                </app-open-advanced>
              </preset>
            </homedown-presets>
        """.trimIndent() + "\n"
        assertEquals(expected, PresetXml.write(listOf(Preset("Mine", appOpen))))
    }

    @Test
    fun `skips invalid presets and keeps the others`() {
        val full = PresetXml.write(listOf(Preset("Full", appOpen)))
            .substringAfter("version=\"1\">").substringBefore("</homedown-presets>")
        val broken = listOf(
            simple("Too fast", "101"),
            simple("Not a number", "fast"),
            simple(" ", "5"),
            "<preset name=\"Empty\" />",
            "<preset name=\"Unknown\"><warp speed=\"9\" /></preset>",
            full.replace("<slider name=\"WALLPAPER_SCALE\" value=\"130\" />", ""),
            full.replace("name=\"ICON_ALPHA_START\" value=\"2\"", "name=\"ICON_ALPHA_START\" value=\"16\""),
            full.replace("<home-scale value=\"85\" />", ""),
            full.replace("x1=\"94\"", "x1=\"-1\""),
        )
        val result = read("\uFEFF" + file(broken.joinToString("") + simple("Good", "5")))
        assertEquals(listOf("Good"), result.presets.map { it.name })
        assertEquals(broken.size, result.unreadable)
    }

    @Test
    fun `refuses files that aren't preset files`() {
        listOf(
            "",
            "hello",
            "<html/>",
            "<homedown-presets version=\"1\">",
            file("", version = "x"),
            "<!DOCTYPE a [<!ENTITY b \"c\">]>" + file(simple("&b;", "5")),
        ).forEach { assertEquals(it, PresetXml.Result.NotAPresetFile, PresetXml.read(it)) }
        assertEquals(PresetXml.Result.NewerVersion, PresetXml.read(file("", version = "2")))
    }
}
