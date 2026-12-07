// The Bluetooth LE probe of docs/agents/emulator.md: tooling for the check between two emulators, never part of the app.
plugins {
    id("com.android.application")
    id("org.jlleitschuh.gradle.ktlint")
}

android {
    namespace = "io.github.iirorantanen.hemascoreboard.probe"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        minSdk = 33 // the level of the Bluetooth permissions and of `cmd bluetooth_manager wait-for-state`
        targetSdk = 36
    }
}
