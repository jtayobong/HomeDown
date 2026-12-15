plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
}

// Release builds get their version from the git tag (-PappVersion=1.2.3, see docs/RELEASING.md).
val appVersion = providers.gradleProperty("appVersion").orNull
val appVersionCode = appVersion?.let { version ->
    val parts = Regex("""(\d+)\.(\d{1,2})\.(\d{1,2})""").matchEntire(version)
        ?: error("appVersion must look like 1.2.3, with at most two digits after each dot: $version")
    val (major, minor, patch) = parts.destructured
    major.toInt() * 10_000 + minor.toInt() * 100 + patch.toInt()
}

android {
    namespace = "io.github.jtayobong.homedown"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "io.github.jtayobong.homedown"
        minSdk = 36
        // Compile against 37, but only opt into behaviour we can test on One UI 8 (API 36).
        targetSdk = 36
        versionCode = appVersionCode ?: 1
        versionName = appVersion ?: "dev"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        viewBinding = true
    }

    buildTypes {
        debug {
            // Locally-signed debug builds install alongside CI-signed releases.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        // The SESL libraries are built for 21, and their inline functions need the same target here.
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

// SESL ships its own forks of these AndroidX/Material modules; drop the stock ones
// pulled in transitively to avoid duplicate classes. (List from tribalfs/sesl-androidx README.)
configurations.implementation {
    exclude("androidx.core", "core")
    exclude("androidx.core", "core-ktx")
    exclude("androidx.customview", "customview")
    exclude("androidx.coordinatorlayout", "coordinatorlayout")
    exclude("androidx.drawerlayout", "drawerlayout")
    exclude("androidx.viewpager2", "viewpager2")
    exclude("androidx.viewpager", "viewpager")
    exclude("androidx.appcompat", "appcompat")
    exclude("androidx.fragment", "fragment")
    exclude("androidx.fragment", "fragment-ktx")
    exclude("androidx.preference", "preference")
    exclude("androidx.recyclerview", "recyclerview")
    exclude("androidx.slidingpanelayout", "slidingpanelayout")
    exclude("androidx.swiperefreshlayout", "swiperefreshlayout")
    exclude("com.google.android.material", "material")

    // oneui-design's QR scanner pulls in ML Kit, which adds INTERNET and a Google upload service.
    // HomeDown is offline and has no scanner (DECISIONS.md D-007).
    exclude(group = "com.google.mlkit")
    exclude(group = "com.google.android.gms")
    exclude(group = "com.google.android.datatransport")
    exclude(group = "com.google.firebase")
}

dependencies {
    implementation(libs.bundles.sesl)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}