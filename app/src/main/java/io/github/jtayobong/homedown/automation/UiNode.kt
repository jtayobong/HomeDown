package io.github.jtayobong.homedown.automation

/** The parts of an accessibility node the engine uses, so it can be tested without Android. */
interface UiNode {
    /** Fully qualified, e.g. `com.example:id/name`. */
    val viewId: String?
    val text: String?
    val isChecked: Boolean
    val isEnabled: Boolean
    val isVisible: Boolean
    val isClickable: Boolean
    val isScrollable: Boolean
    val bounds: Bounds

    /** Null unless the node is a slider. */
    val slider: SliderState?
    val childCount: Int

    fun child(index: Int): UiNode?
    fun click(): Boolean
    fun setProgress(value: Int): Boolean
    fun showOnScreen(): Boolean
    fun scrollForward(): Boolean
}

data class SliderState(val min: Int, val max: Int, val value: Int)

data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
    val centerY get() = (top + bottom) / 2f
}

data class ScreenPoint(val x: Float, val y: Float)

private const val MAX_DEPTH = 40
private const val MAX_NODES = 2_000

/** Depth-first search, bounded so that a cyclic or runaway tree can't hang the engine. */
fun UiNode.find(predicate: (UiNode) -> Boolean): UiNode? {
    var visited = 0
    fun search(node: UiNode, depth: Int): UiNode? {
        if (++visited > MAX_NODES) return null
        if (predicate(node)) return node
        if (depth == MAX_DEPTH) return null
        for (i in 0 until node.childCount) {
            if (visited > MAX_NODES) return null
            node.child(i)?.let { search(it, depth + 1) }?.let { return it }
        }
        return null
    }
    return search(this, 0)
}

fun UiNode.findById(id: String): UiNode? = find { it.viewId == id }

fun UiNode.findSlider(target: SliderTarget): UiNode? =
    (if (target.section == null) this else findById(target.section))?.findById(target.id)

/** The [index]th list row that has its own on/off switch. */
fun UiNode.findSwitchRow(index: Int): UiNode? {
    val list = findById(OneUiTargets.GESTURE_LIST) ?: return null
    return (0 until list.childCount).asSequence()
        .mapNotNull(list::child)
        .filter { it.isClickable && it.findById(OneUiTargets.ROW_SWITCH) != null }
        .elementAtOrNull(index)
}

/** Whether the switch in [bar] is on, or null when it isn't on this screen. */
fun UiNode.switchState(bar: String): Boolean? =
    findById(bar)?.findById(OneUiTargets.SWITCH_BAR_STATE)?.isChecked
