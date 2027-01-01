import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootPlugin
import org.jetbrains.kotlin.gradle.targets.js.npm.NpmExtension

plugins {
    id("com.android.application") version "9.5.3" apply false
    id("com.android.kotlin.multiplatform.library") version "9.5.3" apply false
    id("org.jetbrains.compose") version "1.13.0" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("org.jetbrains.kotlinx.kover") version "0.9.11" apply false
    id("org.jlleitschuh.gradle.ktlint") version "15.0.1"
}

// Node.js is downloaded from the repository in settings.gradle.kts, so the Kotlin plugin adds none of its own.
allprojects {
    plugins.withType<NodeJsPlugin> { the<NodeJsEnvSpec>().downloadBaseUrl = null }
}

// The Kotlin plugin's mocha 11.8.0 asks for serialize-javascript ^6.0.2, which Dependabot alerts 2, 3 and 4 cover; 7.1.3 fixes all three.
// npm ignores overrides while a lock exists, so the 7.x entry in kotlin-js-store/package-lock.json was set by hand.
// Remove this once the Kotlin plugin's mocha asks for serialize-javascript 7.1.3 or later on its own.
// The Kotlin plugin's mocha 11.8.0 asks for minimatch ^9.0.5, which Dependabot alert 6 covers; only minimatch 11.0.1 and later fix it.
// Dependabot alerts 9 and 11 to 13 cover minimatch 11.0.0 to 11.0.24; the range already admits 11.0.25 and later, which fix all four.
// The 11.x entry in the lock was set by hand too. Remove this once the Kotlin plugin's mocha asks for minimatch 11.0.25 or later on its own.
// The Kotlin plugin's mocha 11.8.0 asks for glob ^10.4.5, which Dependabot alert 10 covers; only glob 14.0.6 and later fix it.
// The 14.x entry in the lock was set by hand too. Remove this once the Kotlin plugin's mocha asks for glob 14.0.6 or later on its own.
// Adding an override and its lock entry: docs/agents/npm-lock.md.
plugins.withType<NodeJsRootPlugin> {
    the<NpmExtension>().override("serialize-javascript", "^7.1.3")
    the<NpmExtension>().override("minimatch", "^11.0.1")
    the<NpmExtension>().override("glob", "^14.0.6")
}

// Fails when a file that holds a copy of Fiore's shapes differs from what the master gives (README, Development).
val brandCheck by tasks.registering(Exec::class) {
    commandLine("python3", "scripts/brand/derive.py", "--check")
}
// The Licences of the browser version name only Kotlin (GLOSSARY.md): every npm package is a tool of the build, marked dev in the lock,
// apart from the project's own modules. Fails, naming the package, when the lock gains another one, which the site could contain.
val npmLockCheck = tasks.register("npmLockCheck") {
    val lock = file("kotlin-js-store/package-lock.json")
    inputs.file(lock)
    mustRunAfter("kotlinStorePackageLock") // which fails when the npm lock of the build differs from this one
    doLast {
        @Suppress("UNCHECKED_CAST")
        val packages = (groovy.json.JsonSlurper().parse(lock) as Map<String, Any>)["packages"] as Map<String, Map<String, Any>>
        val own = Regex("(node_modules|packages)/hema-scorepad-[^/]+")
        val shipped = packages.filter { (key, entry) -> key != "" && entry["dev"] != true && !own.matches(key) }.keys
        if (shipped.isNotEmpty()) throw GradleException("npm packages not marked dev in $lock: " + shipped.joinToString())
    }
}
// Fails when scripts/release.sh, run against a throwaway remote, leaves the remote other than a release should (README, Development).
val releaseScriptCheck by tasks.registering(Exec::class) {
    commandLine("sh", "scripts/release-test.sh")
}
// Fails when the Android UI (with the Screen it shares with the desktop app), the browser UI and the bout module write the same text of two or more words in more than one of them (ADR 0026).
val uiWordsCheck by tasks.registering(Exec::class) {
    commandLine("python3", "scripts/ui-words.py")
}
// Fails when "tap" of scripts/emulator.sh, run against a stand-in for adb, taps the wrong place or misses an element.
val emulatorScriptCheck by tasks.registering(Exec::class) {
    commandLine("sh", "scripts/emulator-test.sh")
}
// Fails, printing the number, when two ADRs carry the same one: two branches that each add the next ADR merge without a conflict.
val adrNumberCheck by tasks.registering(Exec::class) {
    commandLine("sh", "-c", "! ls docs/adr | cut -c1-4 | sort | uniq -d | grep .")
}
// The ktlint plugin adds the root check task after this script has run.
tasks.matching { it.name == "check" }.configureEach { dependsOn(adrNumberCheck, brandCheck, emulatorScriptCheck, npmLockCheck, releaseScriptCheck, uiWordsCheck) }
