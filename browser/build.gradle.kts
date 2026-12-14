// The browser version: a screen in plain HTML and CSS and two adapters. It holds no scoring or timing rule (ADR 0002).
import org.jetbrains.kotlin.gradle.ExperimentalJsTestDsl
import java.security.MessageDigest

// The release line in the settings of index.html, as the source has it: empty, so Screen.kt says "Test build" there.
val releaseLine = """<p class="note" id="release"></p>"""

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jlleitschuh.gradle.ktlint")
}

kotlin {
    js {
        // webpack.config.d/ adjusts the dev server. The one test of the module (src/jsTest) runs in mocha in Playwright's WebKit,
        // Safari's engine, through the experimental test {} DSL. Karma, the default test task, is deprecated upstream and would
        // add karma and karma-webpack to the npm lock (Dependabot alert 6).
        browser {
            @OptIn(ExperimentalJsTestDsl::class)
            test { webkit() }
        }
        binaries.executable()
    }

    sourceSets {
        jsMain.dependencies { implementation(project(":bout")) }
        jsTest.dependencies { implementation(kotlin("test")) }
    }
}

// The Licences in the settings (GLOSSARY.md): index.html gets the MIT licence of the scoreboard and the Apache-2.0 text of the one library
// the site contains, the Kotlin standard library, in place of a line. Its npm packages are tools of the build (build.gradle.kts, npmLockCheck).
// The Privacy in the settings and the page privacy.html get privacy.txt, the one source of the privacy text (app/build.gradle.kts), in
// place of a line, with its addresses as links. The Manual and the page manual.html get manual.txt the same way.
tasks.named<ProcessResources>("jsProcessResources") {
    val mit = rootProject.file("LICENSE")
    val apache = rootProject.file("licences/Apache-2.0.txt")
    val privacy = rootProject.file("privacy.txt")
    val manual = rootProject.file("manual.txt")
    inputs.files(mit, apache, privacy, manual)
    fun html(text: String) = text.trimEnd().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    fun linked(text: String) = Regex("https://\\S+").replace(html(text)) { """<a href="${it.value}">${it.value}</a>""" }
    filesMatching(listOf("index.html", "privacy.html", "manual.html")) {
        filter { line ->
            when (line) {
                "@licences@" -> html(
                    "HEMA Scorepad is under the MIT licence.\n\n${mit.readText().trimEnd()}\n\n" +
                        "It contains a library from Kotlin, under the Apache License, Version 2.0.\n\n${apache.readText().trimStart('\n')}",
                )
                "@privacy@" -> linked(privacy.readText())
                "@manual@" -> linked(manual.readText())
                else -> line
            }
        }
    }
}

// The site gets its service worker here and not from the resources: the service worker names every file of the site and a hash
// of their contents, so a change to any file makes it a new version (src/jsMain/sw.js).
// The development server has no service worker, so it never serves a page from a cache.
tasks.named<Sync>("jsBrowserDistribution") {
    val worker = file("src/jsMain/sw.js")
    inputs.file(worker)
    // The release number, as .github/workflows/release.yml hands it in as -Prelease. A local build keeps index.html's empty line.
    val release = providers.gradleProperty("release").orNull
    inputs.property("release", release ?: "")
    doLast {
        if (release != null) {
            val page = destinationDir.resolve("index.html")
            val text = page.readText()
            check(releaseLine in text) { "index.html has no $releaseLine to put the release number in" }
            page.writeText(text.replace(releaseLine, releaseLine.replace("></p>", ">Release $release</p>")))
        }
        // The source map is for the browser's developer tools; the scoreboard does not need it.
        val files = destinationDir.walk().filter { it.isFile && it.extension != "map" }.sorted().toList()
        val digest = MessageDigest.getInstance("SHA-256")
        files.forEach { digest.update(it.readBytes()) }
        val version = digest.digest().take(8).joinToString("") { "%02x".format(it) }
        // "./" is the address of the site itself, which answers with index.html.
        val names = (listOf("./") + files.map { it.relativeTo(destinationDir).invariantSeparatorsPath }).joinToString { "\"$it\"" }
        destinationDir.resolve("sw.js").writeText("const VERSION = \"$version\", FILES = [$names];\n" + worker.readText())
    }
}

// The browser test opens the site as built, service worker included, in a frame of its test page: the site is served beside that page.
val browserTestSite = tasks.register<Sync>("browserTestSite") {
    from(tasks.named("jsBrowserDistribution"))
    // The directory prepareWebpackBundleForKotlinJsTests writes the test page to. The test fails when the site is not there.
    into(layout.buildDirectory.dir("kotlinJsTest/dist/site"))
    mustRunAfter("prepareWebpackBundleForKotlinJsTests")
}
tasks.named("jsBrowserTest") { inputs.files(browserTestSite) }
