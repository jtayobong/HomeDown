plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.jtayobong.homedown"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.jtayobong.homedown"
        minSdk = 36
        // Compile against 37, but only opt into behaviour we can test on One UI 8 (API 36).
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}