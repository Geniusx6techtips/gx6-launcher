// Aura GX6 — native Kotlin, no third-party app libraries.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited, MIT.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.geniusx6.gx6launcher"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.geniusx6.gx6launcher"
        minSdk = 24
        targetSdk = 34
        versionCode = 6
        versionName = "3.0.0"
    }
    // Two distribution flavours, same app:
    //  - github: in-app updater (checks GitHub Releases, downloads APK)
    //  - fdroid: updater compiled out (src/fdroid stub, no network code),
    //    INTERNET + ACCESS_NETWORK_STATE + REQUEST_INSTALL_PACKAGES
    //    removed in the fdroid manifest overlay; updates come from
    //    F-Droid itself. This is the flavour F-Droid builds.
    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
        }
        create("fdroid") {
            dimension = "distribution"
            buildConfigField("boolean", "SELF_UPDATE_ENABLED", "false")
        }
    }
    buildFeatures { buildConfig = true }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    // Deliberately empty: Kotlin stdlib (Apache-2.0) only.
}
