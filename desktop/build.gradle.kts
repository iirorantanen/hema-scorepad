import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

// The desktop app (ADR 0041): the Screen the Android app shares, in a window, with a file store, the sound and the Clicker's keys.
// It holds no scoring or timing rule.
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

dependencies {
    implementation(project(":screen"))
    implementation(compose.desktop.currentOs)
    // Dispatchers.Main, which the view model's scope runs on, is the AWT event thread.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
    // The window's X11 identifier and kernel32, for keeping the display awake (Awake.kt).
    implementation("net.java.dev.jna:jna:5.19.1")
    // BlueZ over the system D-Bus, for hosting judges and spectators on Linux (Bluez.kt, ADR 0044).
    implementation("com.github.hypfvieh:dbus-java-core:5.2.2")
    implementation("com.github.hypfvieh:dbus-java-transport-native-unixsocket:5.2.2")
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
}

// The name (ADR 0004) of the installers, the installed app and its window, and the scoreboard's identity on a computer, the
// Android app's application ID (ADR 0003).
val appName = "HEMA Scorepad"
val identity = "io.github.iirorantanen.hemascoreboard"

// The release number: the Android app's versionName, the one literal scripts/release.sh raises (ADR 0005).
val release = checkNotNull(Regex("""versionName = "(.*)"""").find(rootProject.file("app/build.gradle.kts").readText())) {
    "app/build.gradle.kts has no versionName literal"
}.groupValues[1]

// The project each library comes from, by its group or the start of its group, in the order the Licences name them.
val projectNames = linkedMapOf(
    "androidx" to "AndroidX",
    "org.jetbrains.compose" to "Compose Multiplatform",
    "org.jetbrains.androidx" to "Compose Multiplatform",
    "org.jetbrains.skiko" to "Skiko",
    "org.jetbrains.runtime" to "JetBrains Runtime",
    "org.jetbrains.kotlin" to "Kotlin",
    "org.jetbrains" to "Kotlin", // JetBrains annotations, which the Kotlin standard library depends on
    "org.jetbrains.kotlinx" to "kotlinx",
    "org.jspecify" to "JSpecify",
    "net.java.dev.jna" to "JNA",
)

// The projects under the MIT licence, by their group, with the file of the licence and its copyright, in the order the Licences name them.
val mitProjects = linkedMapOf(
    "com.github.hypfvieh" to ("dbus-java" to "licences/dbus-java-MIT.txt"),
    "org.slf4j" to ("SLF4J" to "licences/SLF4J-MIT.txt"), // which dbus-java logs through
)

// The Licences in the settings (GLOSSARY.md), as the resource licences.txt: the MIT licence of the scoreboard, the projects of the
// libraries the app contains with the Apache-2.0 text they are under, the licence of Skia, which Skiko's native library holds, the
// licence of each project under the MIT licence, and where the licences of the Java runtime are. Fails, naming the library, when
// the app gains one from a project not named above.
// shortcut: trusts what was read on 2026-12-15, that every library of a project named in projectNames is under Apache-2.0 and holds
// no NOTICE (JNA offers Apache-2.0 or the LGPL), and on 2026-12-18, that dbus-java and SLF4J are under the MIT licence, where the
// Android app's build reads each POM (app/build.gradle.kts); and names Skia alone of what Skiko's native library holds. Read them
// again when a version changes, and share the Android check when the two lists drift.
val licences = tasks.register("licences") {
    val libraries = configurations.runtimeClasspath.get().incoming.artifactView { componentFilter { it is ModuleComponentIdentifier } }.artifacts
    val mit = rootProject.file("LICENSE")
    val apache = rootProject.file("licences/Apache-2.0.txt")
    val skia = rootProject.file("licences/Skia-BSD-3-Clause.txt")
    val mitTexts = mitProjects.mapValues { rootProject.file(it.value.second) }
    val output = layout.buildDirectory.file("generated/licences/licences.txt")
    inputs.files(libraries.artifactFiles, mit, apache, skia, mitTexts.values)
    outputs.file(output)
    doLast {
        val groups = libraries.artifacts.map { (it.id.componentIdentifier as ModuleComponentIdentifier).group }.distinct()
        val found = groups.associateWith { group -> projectNames.keys.filter { group == it || group.startsWith("$it.") }.maxByOrNull { it.length } }
        val unnamed = found.filter { it.value == null && it.key !in mitProjects }.keys
        if (unnamed.isNotEmpty()) throw GradleException("Libraries from a project the Licences do not name: add each group to `projectNames`: " + unnamed.joinToString())
        val names = projectNames.filterKeys { it in found.values }.values.distinct()
        val mitNames = mitProjects.filterKeys { it in groups }
        output.get().asFile.writeText(
            "HEMA Scorepad is under the MIT licence.\n\n${mit.readText().trimEnd()}\n\n" +
                "It contains libraries from ${names.dropLast(1).joinToString(", ")} and ${names.last()}, under the Apache License, Version 2.0, " +
                "which is one of the two licences JNA offers. The text after that licence comes with Skia, which Skiko contains. " +
                "It also contains ${mitNames.values.joinToString(" and ") { it.first }}, each under the MIT licence, whose texts come last.\n\n" +
                "The app comes with a Java runtime, OpenJDK, under the GNU General Public License, version 2, with the Classpath Exception. " +
                "Its licence texts are in the folder \"legal\" of the runtime, in the folder the app is installed in.\n\n" +
                apache.readText().trimStart('\n') +
                "\n\nWith Skia:\n\n${skia.readText().trim()}\n" +
                mitNames.entries.joinToString("") { (group, project) -> "\nWith ${project.first}:\n\n${mitTexts.getValue(group).readText().trim()}\n" },
        )
    }
}
tasks.named("check") { dependsOn(licences) }

// What the app reads as resources: the Licences, the Privacy and the Manual of the settings, each from the one source of its text
// (app/build.gradle.kts), and the icon of the window, the browser version's (scripts/brand/derive.py).
val icon = rootProject.file("browser/src/jsMain/resources/icon-512.png")
val texts = tasks.register<Sync>("texts") {
    from(licences, rootProject.file("privacy.txt"), rootProject.file("manual.txt"))
    from(icon) { rename { "icon.png" } }
    into(layout.buildDirectory.dir("generated/texts"))
}
sourceSets.main { resources.srcDir(texts) }

compose.desktop {
    application {
        mainClass = "io.github.iirorantanen.hemascoreboard.desktop.MainKt"
        // The window's title, and the release number the settings show in an installed app (Main.kt, DesktopPlatform.kt).
        jvmArgs += listOf("-Dscoreboard.name=$appName", "-Dscoreboard.release=$release")

        // Unsigned installers, one per system, each built on its own system: the .msi, the .dmg and the .deb (README, Install).
        // The AppImage is not a target format here: Compose's is the app image, which packageAppImage below wraps.
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = appName
            packageVersion = release
            description = "Scoreboard for one bout of HEMA sparring"
            vendor = appName
            // A screen reader on Windows reaches a Java app through this module.
            modules("jdk.accessibility")
            // dbus-java reads the user's ID through it to sign in to the system bus: without it every computer cannot host.
            modules("jdk.security.auth")
            linux {
                // The package's name is the identity: an install of a later release replaces this one.
                packageName = identity
                iconFile.set(icon)
            }
            // The icons of the other two installers show the same square of Fiore, and scripts/brand/derive.py writes them.
            macOS {
                bundleID = identity
                iconFile.set(project.file("icon.icns"))
            }
            windows {
                iconFile.set(project.file("icon.ico"))
                // An .msi takes three numbers, and the release number has two or three.
                msiPackageVersion = (release.split(".") + listOf("0", "0")).take(3).joinToString(".")
                // The same in every release, as the application ID is on Android (ADR 0003): an install of a later release replaces this one.
                upgradeUuid = "6c021171-7db0-41ba-ae28-cd5da117e7b1"
                menu = true
            }
        }
    }
}

// The AppImage (ADR 0045): the app image in one file that any 64-bit Intel or AMD Linux runs, with the .desktop entry
// (desktop/appimage) and Fiore for a tool that adds it to the menu. appimagetool wraps it with the static type-2 runtime, which
// needs no libfuse2, and embeds no update information: the app does not update itself (ADR 0041). The address of each of the two,
// at a pinned release, with the SHA-256 that release gave on 2026-12-21: a download that differs stops the build.
val appImageTool = "https://github.com/AppImage/appimagetool/releases/download/1.9.1/appimagetool-x86_64.AppImage" to
    "ed4ce84f0d9caff66f50bcca6ff6f35aae54ce8135408b3fa33abfc3cb384eb0"
val appImageRuntime = "https://github.com/AppImage/type2-runtime/releases/download/20251108/runtime-x86_64" to
    "2fca8b443c92510f1483a883f60061ad09b46b978b2631c807cd873a47ec260d"
val appDir = tasks.register<Sync>("appDir") {
    from(tasks.named("createDistributable")) { eachFile { path = path.substringAfter('/') } } // without the folder "HEMA Scorepad"
    from("appimage")
    from(icon) { rename { "$identity.png" } }
    into(layout.buildDirectory.dir("appimage/AppDir"))
    includeEmptyDirs = false
    // The runtime's licence texts are read-only, and a copy over one from an earlier build is refused.
    doFirst { destinationDir.deleteRecursively() }
}
tasks.register<Exec>("packageAppImage") {
    val pins = listOf(appImageTool, appImageRuntime)
    // Each download under its SHA-256, so a raised pin is a new file.
    val (tool, runtime) = pins.map { layout.buildDirectory.file("appimage/tools/${it.second}").get().asFile }
    val output = layout.buildDirectory.file("compose/binaries/main/AppImage/hema-scorepad-$release.AppImage").get().asFile
    inputs.files(appDir)
    inputs.property("pins", pins.map { it.second })
    outputs.file(output)
    doFirst {
        check(System.getProperty("os.name") == "Linux" && System.getProperty("os.arch") == "amd64") { "The AppImage is built on 64-bit Intel or AMD Linux" }
        output.parentFile.mkdirs()
        tool.parentFile.mkdirs()
        for ((address, sha256) in pins) {
            val file = tool.resolveSibling(sha256)
            fun found() = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
            // A file a stopped download left is fetched again.
            if (!file.exists() || found() != sha256) uri(address).toURL().openStream().use { Files.copy(it, file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
            if (found() != sha256) {
                file.delete()
                throw GradleException("$address has SHA-256 ${found()}, not the pinned $sha256")
            }
        }
        tool.setExecutable(true)
    }
    // appimagetool is an AppImage itself: extracted, it runs where FUSE is missing, as on the release runner.
    environment("APPIMAGE_EXTRACT_AND_RUN", "1")
    environment("ARCH", "x86_64")
    commandLine(tool, "--runtime-file", runtime, appDir.get().destinationDir, output)
}
