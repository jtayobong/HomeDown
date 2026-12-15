package io.github.jtayobong.homedown.data

import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Reads and writes presets as an XML file that people can share. Values are the raw ones described in
 * Tuning.kt, and names are the enum constant names. Files come from anywhere, so nothing in them is
 * trusted: each preset goes through the models' own checks.
 */
object PresetXml {
    /** Raise this only when older versions of the app couldn't read the file correctly. */
    private const val VERSION = 1
    private const val MAX_NAME_LENGTH = 50

    sealed interface Result {
        /** @property unreadable How many presets in the file were skipped because they aren't valid. */
        data class Presets(val presets: List<Preset>, val unreadable: Int) : Result
        data object NotAPresetFile : Result
        data object NewerVersion : Result
    }

    fun write(presets: List<Preset>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<homedown-presets version=\"$VERSION\">\n")
        presets.forEach { preset ->
            append("  <preset name=\"${escape(preset.name)}\">\n")
            writeTuning(preset.tuning)
            append("  </preset>\n")
        }
        append("</homedown-presets>\n")
    }

    /** Every preset gets a new id, so importing never replaces a saved one. */
    fun read(xml: String): Result {
        val root = parse(xml)?.takeIf { it.tagName == "homedown-presets" } ?: return Result.NotAPresetFile
        val version = root.getAttribute("version").toIntOrNull() ?: return Result.NotAPresetFile
        if (version > VERSION) return Result.NewerVersion
        val elements = root.children("preset")
        val presets = elements.mapNotNull { element ->
            try {
                Preset(element.getAttribute("name").trim().take(MAX_NAME_LENGTH), readTuning(element))
            } catch (_: IllegalArgumentException) {
                // A missing, unknown or out-of-range value.
                null
            }
        }
        return Result.Presets(presets, unreadable = elements.size - presets.size)
    }

    private fun StringBuilder.writeTuning(tuning: Tuning) {
        when (tuning) {
            is HomeGestureTuning.Style -> append("    <home-gesture-style style=\"${tuning.style.name}\" />\n")
            is HomeGestureTuning.Simple -> append("    <home-gesture-simple speed=\"${tuning.speed}\" />\n")
            is HomeGestureTuning.Advanced ->
                writeAdvanced("home-gesture-advanced", tuning.sliders, tuning.homeMotion, tuning.curves)
            is AppOpenTuning.Advanced ->
                writeAdvanced("app-open-advanced", tuning.sliders, tuning.homeMotion, tuning.curves)
        }
    }

    private fun StringBuilder.writeAdvanced(
        tag: String,
        sliders: Map<out Enum<*>, Int>,
        motion: HomeMotion,
        curves: Map<out Enum<*>, CubicBezier>,
    ) {
        append("    <$tag>\n")
        sliders.forEach { (slider, value) -> append("      <slider name=\"${slider.name}\" value=\"$value\" />\n") }
        when (motion) {
            is HomeMotion.Scale -> append("      <home-scale value=\"${motion.value}\" />\n")
            is HomeMotion.VerticalMove -> append("      <home-vertical-move value=\"${motion.value}\" />\n")
        }
        curves.forEach { (curve, value) ->
            append("      <curve name=\"${curve.name}\"")
            append(" x1=\"${value.x1}\" y1=\"${value.y1}\" x2=\"${value.x2}\" y2=\"${value.y2}\" />\n")
        }
        append("    </$tag>\n")
    }

    private fun readTuning(preset: Element): Tuning {
        val tuning = requireNotNull(preset.children().singleOrNull()) { "a preset needs exactly one tuning" }
        return when (tuning.tagName) {
            "home-gesture-style" -> HomeGestureTuning.Style(HomeGestureStyle.valueOf(tuning.getAttribute("style")))
            "home-gesture-simple" -> HomeGestureTuning.Simple(tuning.int("speed"))
            "home-gesture-advanced" -> HomeGestureTuning.Advanced(
                tuning.readSliders(HomeGestureSlider::valueOf),
                tuning.readMotion(),
                tuning.readCurves(HomeGestureCurve::valueOf),
            )
            "app-open-advanced" -> AppOpenTuning.Advanced(
                tuning.readSliders(AppOpenSlider::valueOf),
                tuning.readMotion(),
                tuning.readCurves(AppOpenCurve::valueOf),
            ).also {
                val start = it.sliders.getValue(AppOpenSlider.ICON_ALPHA_START)
                require(start <= it.sliders.getValue(AppOpenSlider.ICON_ALPHA_END)) { "icon alpha ends before it starts" }
            }
            else -> throw IllegalArgumentException("unknown tuning ${tuning.tagName}")
        }
    }

    private fun <T> Element.readSliders(key: (String) -> T): Map<T, Int> =
        children("slider").associate { key(it.getAttribute("name")) to it.int("value") }

    private fun <T> Element.readCurves(key: (String) -> T): Map<T, CubicBezier> = children("curve").associate {
        key(it.getAttribute("name")) to CubicBezier(it.int("x1"), it.int("y1"), it.int("x2"), it.int("y2"))
    }

    private fun Element.readMotion(): HomeMotion {
        val scale = children("home-scale").map { HomeMotion.Scale(it.int("value")) }
        val move = children("home-vertical-move").map { HomeMotion.VerticalMove(it.int("value")) }
        return requireNotNull((scale + move).singleOrNull()) { "needs exactly one home motion" }
    }

    private fun Element.int(attribute: String): Int = getAttribute(attribute).toInt()

    private fun Element.children(): List<Element> =
        (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }

    private fun Element.children(tag: String) = children().filter { it.tagName == tag }

    private fun parse(xml: String): Element? {
        // Our files never have one, and it is what entity attacks need.
        if (xml.contains("<!DOCTYPE", ignoreCase = true)) return null
        return try {
            DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .apply { setErrorHandler(null) }
                .parse(InputSource(StringReader(xml.removePrefix("\uFEFF"))))
                .documentElement
        } catch (_: SAXException) {
            null
        }
    }

    /** Also drops characters that XML can't hold at all, such as most control characters. */
    private fun escape(text: String) = buildString {
        text.codePoints().forEach { char ->
            when (char) {
                '&'.code -> append("&amp;")
                '<'.code -> append("&lt;")
                '>'.code -> append("&gt;")
                '"'.code -> append("&quot;")
                0x9, 0xA, 0xD -> append("&#$char;")
                in 0x20..0xD7FF, in 0xE000..0xFFFD, in 0x10000..0x10FFFF -> appendCodePoint(char)
            }
        }
    }
}
