package io.github.jtayobong.homedown.automation

/** Everything the engine can see of, and do to, Home Up. Implemented by the accessibility service. */
interface HomeUpDriver {
    val density: Float

    /** Home Up's current screen, read fresh on every call. Null while Home Up isn't in front. */
    fun root(): UiNode?

    fun launchHomeUp(): Boolean
    fun goBack(): Boolean
    fun returnToApp()

    /** Drags through [path]; a single point is a tap. False if it was cut short, as a touch by the user does. */
    suspend fun gesture(path: List<ScreenPoint>, durationMs: Long): Boolean
}
