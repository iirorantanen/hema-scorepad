import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootPlugin
import org.jetbrains.kotlin.gradle.targets.js.npm.NpmExtension

plugins {
    id("com.android.application") version "9.5.1" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("org.jetbrains.kotlinx.kover") version "0.9.11" apply false
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
}

// Node.js is downloaded from the repository in settings.gradle.kts, so the Kotlin plugin adds none of its own.
allprojects {
    plugins.withType<NodeJsPlugin> { the<NodeJsEnvSpec>().downloadBaseUrl = null }
}

// The Kotlin plugin's mocha 11.7.6 asks for serialize-javascript ^6.0.2, which Dependabot alerts 2, 3 and 4 cover; 7.1.3 fixes all three.
// npm ignores overrides while a lock exists, so the 7.x entry in kotlin-js-store/package-lock.json was set by hand.
// Remove this once the Kotlin plugin's mocha asks for serialize-javascript 7.1.3 or later on its own.
// The Kotlin plugin's mocha 11.7.6 asks for minimatch ^9.0.5, which Dependabot alert 6 covers; only minimatch 11.0.1 and later fix it.
// The 11.x entry in the lock was set by hand too. Remove this once the Kotlin plugin's mocha asks for minimatch 11.0.1 or later on its own.
// Adding an override and its lock entry: docs/agents/npm-lock.md.
plugins.withType<NodeJsRootPlugin> {
    the<NpmExtension>().override("serialize-javascript", "^7.1.3")
    the<NpmExtension>().override("minimatch", "^11.0.1")
}

// Fails when a file that holds a copy of Fiore's shapes differs from what the master gives (README, Development).
val brandCheck by tasks.registering(Exec::class) {
    commandLine("python3", "scripts/brand/derive.py", "--check")
}
// The ktlint plugin adds the root check task after this script has run.
tasks.matching { it.name == "check" }.configureEach { dependsOn(brandCheck) }
