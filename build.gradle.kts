// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // Only raises the Kotlin version used by AGP 9's built-in Kotlin support.
    // Never apply this plugin in a module (AGP 9 rejects it).
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}