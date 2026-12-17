import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The Screen and the view model behind it: the Compose UI the Android app and the desktop app share (ADR 0041).
// It holds no scoring or timing rule, and no Android API: what a version does its own way sits behind Platform, Link and DeviceEffects.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

kotlin {
    androidLibrary {
        namespace = "io.github.iirorantanen.hemascoreboard.screen"
        // As the Android app's (app/build.gradle.kts).
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
    }
    jvm {
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":bout"))
            // Compose Multiplatform: on Android these are the Jetpack Compose libraries themselves.
            api("org.jetbrains.compose.foundation:foundation:1.13.0")
            api("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel:2.11.0")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}
