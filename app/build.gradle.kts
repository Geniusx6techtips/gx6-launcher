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
        versionCode = 2
        versionName = "1.0.1"
    }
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
