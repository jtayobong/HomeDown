package io.github.jtayobong.homedown.compat

/** One UI version as encoded in `ro.build.version.oneui`, e.g. `80500` for One UI 8.5. */
@JvmInline
value class OneUiVersion(val code: Int) : Comparable<OneUiVersion> {
    val major: Int get() = code / 10_000
    val minor: Int get() = code / 100 % 100

    override fun compareTo(other: OneUiVersion): Int = code.compareTo(other.code)

    override fun toString(): String = "$major.$minor"

    companion object {
        val MIN_SUPPORTED = OneUiVersion(80_000)

        /** Returns null when the property is missing or malformed. */
        fun parse(raw: String?): OneUiVersion? =
            raw?.trim()?.toIntOrNull()?.takeIf { it > 0 }?.let(::OneUiVersion)
    }
}
