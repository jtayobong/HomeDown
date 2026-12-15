package io.github.jtayobong.homedown.data

import kotlinx.serialization.Serializable
import java.util.UUID

/** A preset saved by the user. Presets that ship with the app are [BuiltInPreset]s. */
@Serializable
data class Preset(
    val name: String,
    val tuning: Tuning,
    val id: String = UUID.randomUUID().toString(),
) {
    init {
        require(name.isNotBlank()) { "name must not be blank" }
        require(id.isNotBlank()) { "id must not be blank" }
    }
}
