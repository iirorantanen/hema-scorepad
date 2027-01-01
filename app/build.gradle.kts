import org.w3c.dom.Node
import org.w3c.dom.NodeList
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.xpath.XPath
import javax.xml.xpath.XPathConstants
import javax.xml.xpath.XPathFactory

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

// Optional release inputs, set by .github/workflows/release.yml as -P flags or
// ORG_GRADLE_PROJECT_* environment variables. Local builds need none of them.
fun releaseInput(name: String): String? = providers.gradleProperty(name).orNull

android {
    namespace = "io.github.iirorantanen.hemascorepad"
    compileSdk {
        version = release(37) { minorApiLevel = 1 } // Compose 1.13 needs 37.1
    }

    defaultConfig {
        applicationId = "io.github.iirorantanen.hemascorepad" // the same in every release from 1.10 (ADR 0046)
        minSdk = 26 // first level with VibrationEffect, so vibration needs no legacy branch (ADR 0003)
        targetSdk = 36
        // Literals, one per line: F-Droid reads them from this file without running Gradle (ADR 0005). Those of the latest
        // release: scripts/release.sh raises both, commits and tags, which .github/workflows/release.yml checks.
        versionCode = 19
        versionName = "1.10"
        manifestPlaceholders["label"] = "Scorepad"
        buildConfigField("String", "COMMIT", "null")
        // The edition (GLOSSARY.md): false in the main edition, true in the Play edition, which has no Deluxe (ADR 0008).
        buildConfigField("boolean", "PLAY_EDITION", "false")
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
        // The Play edition's upload key (ADR 0008), made by scripts/setup-play-upload-key.sh. Never the release key.
        releaseInput("playUploadStoreFile")?.let { path ->
            create("playUpload") {
                storeFile = file(path)
                storePassword = releaseInput("playUploadStorePassword")
                keyAlias = releaseInput("playUploadKeyAlias")
                keyPassword = releaseInput("playUploadKeyPassword")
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
        // The Play edition as build types, not product flavors, so the main edition's tasks and output paths stay as they are.
        // Its bundle: `bundlePlay`, unsigned without the upload key's inputs.
        create("play") {
            initWith(getByName("release"))
            applicationIdSuffix = ".play"
            signingConfig = signingConfigs.findByName("playUpload")
            buildConfigField("boolean", "PLAY_EDITION", "true")
            matchingFallbacks += "release"
        }
        // The Play edition's test build: installs next to both editions and the main edition's test build.
        create("playDebug") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".play.test"
            signingConfig = signingConfigs.getByName("debug")
            manifestPlaceholders["label"] = "Test Scorepad Play"
            buildConfigField("boolean", "PLAY_EDITION", "true")
            matchingFallbacks += "debug"
        }
    }

    // The main edition and its test build have a TV entry and its banner, each with its own name on it. The Play edition has none (ADR 0056).
    sourceSets {
        listOf("release", "debug").forEach {
            getByName(it).manifest.srcFile("src/tv/AndroidManifest.xml")
            getByName(it).res.directories += "src/tv/res"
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
    implementation(project(":screen"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.13.0")
    // Film a bout (ADR 0038): the camera, the video, and the effect that draws the strip into the frames.
    val camera = "1.7.0"
    implementation("androidx.camera:camera-camera2:$camera")
    implementation("androidx.camera:camera-lifecycle:$camera")
    implementation("androidx.camera:camera-video:$camera")
    implementation("androidx.camera:camera-view:$camera")
    implementation("androidx.camera:camera-effects:$camera")
    testImplementation(kotlin("test-junit")) // what kotlin("test") resolves to in the desktop app's tests
}

// The Licences in the settings (GLOSSARY.md): the MIT licence of the scoreboard, the projects of the libraries in the release
// build and the Apache-2.0 text those libraries are under, as the asset licences.txt of every build.
// Fails, naming the library, when a library of the release build declares a licence other than Apache-2.0 or none, following
// parent POMs, or holds a NOTICE file, which Apache-2.0 would have the app show as well, unless `otherTexts` names the text
// the Licences show for it. Run by `check` and by every build.
abstract class Licences : DefaultTask() {
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
}

// The project each library comes from, by its group or the first part of its group, in the order the Licences name them.
val projectNames = linkedMapOf(
    "androidx" to "AndroidX",
    // The Screen's libraries (screen/build.gradle.kts), which on Android pass on to the AndroidX ones.
    "org.jetbrains.compose.animation" to "Compose Multiplatform",
    "org.jetbrains.compose.foundation" to "Compose Multiplatform",
    "org.jetbrains.compose.runtime" to "Compose Multiplatform",
    "org.jetbrains.compose.ui" to "Compose Multiplatform",
    "org.jetbrains.androidx.lifecycle" to "Compose Multiplatform",
    "org.jetbrains.kotlin" to "Kotlin",
    "org.jetbrains" to "Kotlin", // JetBrains annotations, which the Kotlin standard library depends on
    "org.jetbrains.kotlinx" to "kotlinx",
    "org.jspecify" to "JSpecify",
    "com.google.guava" to "Guava",
    "com.google.dagger" to "Dagger",
    "com.google.auto.value" to "AutoValue",
    "jakarta.inject" to "Jakarta Dependency Injection",
    "javax.inject" to "JSR 330",
    "com.google.code.findbugs" to "JSR 305",
    "org.checkerframework" to "Checker Framework",
    "com.google.errorprone" to "Error Prone",
    "com.google.j2objc" to "J2ObjC",
)

// The libraries the Licences hold although they are under more than Apache-2.0 or hold a NOTICE, all brought by the camera
// library (ADR 0038): each with the text the Licences show for it in full, a file of this repository or one inside the
// library's archive. Read on 2026-12-14.
// shortcut: a library named here passes whatever it declares later; read its licences again when its version changes.
val otherTexts = mapOf(
    "androidx.camera:camera-core" to "licences/libyuv-BSD-3-Clause.txt", // its native code holds libyuv, as its POM says
    "org.checkerframework:checker-qual" to "META-INF/LICENSE.txt", // MIT
    "jakarta.inject:jakarta.inject-api" to "META-INF/NOTICE.md",
)
val apacheLicence = Regex("""Apache.*2\.0|apache\.org/licenses/LICENSE-2\.0""", RegexOption.IGNORE_CASE)
val xpath: XPath = XPathFactory.newInstance().newXPath()

/** The name and address of each licence the POM of [coordinates] declares, or the first parent POM that declares one. */
fun declaredLicences(coordinates: String): List<String> {
    val pom = configurations.detachedConfiguration(dependencies.create("$coordinates@pom")).singleFile
    val pomDocument = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(pom)
    val licences = xpath.evaluate("/project/licenses/license", pomDocument, XPathConstants.NODESET) as NodeList
    if (licences.length > 0) return (0 until licences.length).map { xpath.evaluate("concat(name, ' ', url)", licences.item(it)) }
    val parent = xpath.evaluate("/project/parent", pomDocument, XPathConstants.NODE) as Node? ?: return emptyList()
    return declaredLicences(xpath.evaluate("concat(groupId, ':', artifactId, ':', version)", parent))
}

/** Whether the archive holds a file named NOTICE, also inside an archive it holds, as the classes of an AAR. */
fun holdsNotice(archive: ZipInputStream): Boolean = generateSequence { archive.nextEntry }.any {
    it.name.substringAfterLast('/').startsWith("NOTICE", ignoreCase = true) || it.name.endsWith(".jar") && holdsNotice(ZipInputStream(archive))
}

// Set below, once the release build's variant exists.
var releaseLibraries: ArtifactCollection? = null

val licences = tasks.register<Licences>("licences") {
    outputDir = layout.buildDirectory.dir("generated/licences")
    val mit = rootProject.file("LICENSE")
    val apache = rootProject.file("licences/Apache-2.0.txt")
    inputs.file(mit)
    inputs.dir(rootProject.file("licences"))
    doLast {
        val found = mutableSetOf<String>()
        val others = mutableListOf<String>()
        val libraries = checkNotNull(releaseLibraries) { "The Licences name the libraries of the release build, which has no variant" }
        val problems = libraries.artifacts.mapNotNull { library ->
            val id = library.id.componentIdentifier as ModuleComponentIdentifier
            val projectName = projectNames[id.group] ?: projectNames[id.group.substringBefore('.')]
            val declared = declaredLicences(id.displayName)
            val module = "${id.group}:${id.module}"
            val other = otherTexts[module]
            when {
                other != null && projectName != null -> null.also {
                    found += projectName
                    val text = if (other.startsWith("licences/")) {
                        rootProject.file(other).readText()
                    } else {
                        ZipFile(library.file).use { zip -> zip.getInputStream(checkNotNull(zip.getEntry(other)) { "$module holds no $other" }).reader().readText() }
                    }
                    others += "With $module:\n\n${text.trim()}"
                }
                declared.isEmpty() -> "${id.displayName} declares no licence"
                declared.any { !apacheLicence.containsMatchIn(it) } -> "${id.displayName} declares ${declared.joinToString(" and ")}"
                ZipInputStream(library.file.inputStream()).use(::holdsNotice) -> "${id.displayName} holds a NOTICE file"
                projectName == null -> "${id.displayName} comes from a project the Licences do not name: add its group to `projectNames` above"
                else -> null.also { found += projectName }
            }
        }
        if (problems.isNotEmpty()) throw GradleException("The Licences hold only Apache-2.0 libraries with no NOTICE:\n" + problems.joinToString("\n"))
        val names = projectNames.values.distinct().filter { it in found }
        val namesInText = if (names.size == 1) names.single() else names.dropLast(1).joinToString(", ") + " and " + names.last()
        outputDir.file("licences.txt").get().asFile.writeText(
            "HEMA Scorepad is under the MIT licence.\n\n${mit.readText().trimEnd()}\n\n" +
                "It contains libraries from $namesInText, under the Apache License, Version 2.0." +
                (if (others.isEmpty()) "" else " The texts after that licence come with the libraries they name.") +
                "\n\n${apache.readText().trimStart('\n')}" +
                others.sorted().joinToString("") { "\n\n$it\n" },
        )
    }
}
tasks.named("check") { dependsOn(licences, "bundlePlay") }

// The Privacy and the Manual in the settings (GLOSSARY.md): privacy.txt and manual.txt, the one source of each text, as assets of every build.
// The browser version and the pages privacy.html and manual.html are built from the same files (browser/build.gradle.kts).
abstract class RootText : DefaultTask() {
    @get:InputFile abstract val source: RegularFileProperty

    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction fun copy() {
        val file = source.get().asFile
        file.copyTo(outputDir.file(file.name).get().asFile, overwrite = true)
    }
}

val privacy = tasks.register<RootText>("privacy") {
    source = rootProject.layout.projectDirectory.file("privacy.txt")
    outputDir = layout.buildDirectory.dir("generated/privacy")
}
val manual = tasks.register<RootText>("manual") {
    source = rootProject.layout.projectDirectory.file("manual.txt")
    outputDir = layout.buildDirectory.dir("generated/manual")
}

androidComponents {
    onVariants { variant ->
        // The release build's libraries, whichever build gets the text. Project modules, such as :bout, are the scoreboard's own.
        if (variant.buildType == "release") {
            val libraries = variant.runtimeConfiguration.incoming.artifactView {
                componentFilter { it is ModuleComponentIdentifier }
            }.artifacts
            releaseLibraries = libraries
            licences.configure { inputs.files(libraries.artifactFiles) }
        }
        variant.sources.assets?.addGeneratedSourceDirectory(licences, Licences::outputDir)
        variant.sources.assets?.addGeneratedSourceDirectory(privacy, RootText::outputDir)
        variant.sources.assets?.addGeneratedSourceDirectory(manual, RootText::outputDir)
    }
}
