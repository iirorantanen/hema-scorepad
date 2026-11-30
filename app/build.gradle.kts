plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

// Optional release inputs, set by .github/workflows/release.yml as -P flags or
// ORG_GRADLE_PROJECT_* environment variables. Local builds need none of them.
fun releaseInput(name: String): String? = providers.gradleProperty(name).orNull

android {
    namespace = "io.github.iirorantanen.hemascoreboard"
    compileSdk {
        version = release(37) { minorApiLevel = 1 } // Compose 1.13 needs 37.1
    }

    defaultConfig {
        applicationId = "io.github.iirorantanen.hemascoreboard" // the same in every release (ADR 0003)
        minSdk = 26 // first level with VibrationEffect, so vibration needs no legacy branch (ADR 0003)
        targetSdk = 36
        // Literals, one per line: F-Droid reads them from this file without running Gradle (ADR 0005). A release raises both
        // in a commit and tags that commit with "v" and the version name, which .github/workflows/release.yml checks.
        versionCode = 14
        versionName = "1.5"
        manifestPlaceholders["label"] = "Scorepad"
        buildConfigField("String", "COMMIT", "null")
    }

    signingConfigs {
        // Committed, unlike the release key (ADR 0001): a test build has its own application ID, so this key cannot sign
        // anything that updates the released app. One key everywhere lets test builds from GitHub and from a development
        // machine install over each other.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        releaseInput("signingStoreFile")?.let { path ->
            create("release") {
                storeFile = file(path)
                storePassword = releaseInput("signingStorePassword")
                keyAlias = releaseInput("signingKeyAlias")
                keyPassword = releaseInput("signingKeyPassword")
            }
        }
    }

    buildTypes {
        // Without the signing inputs there is no "release" config and the APK stays unsigned.
        release { signingConfig = signingConfigs.findByName("release") }
        // The test build: installs next to the released app. Its settings name the commit handed in as -Pcommit, if any.
        debug {
            applicationIdSuffix = ".test"
            manifestPlaceholders["label"] = "Test Scorepad"
            val commit = providers.gradleProperty("commit").orNull?.take(7)
            buildConfigField("String", "COMMIT", if (commit == null) "null" else "\"$commit\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // AGP's Compose Preview tasks refuse to be created without it, which breaks `./gradlew tasks --all`.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":bout"))
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.13.0")
}
