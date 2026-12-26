import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.maven.MavenModule
import org.gradle.maven.MavenPomArtifact

plugins {
    id("reroll.compose")
}

kotlin {
    sourceSets {
        // The composition root of the desktop game: the window, and the use cases over the adapters handed to the UI.
        jvmMain.dependencies {
            implementation(project(":reroll-adapters:input:ui-compose"))
            implementation(project(":reroll-application:usecase"))
            implementation(project(":reroll-adapters:output:content-yaml"))
            // The player's saves, kept as files.
            implementation(project(":reroll-adapters:output:save-json"))
            // The game's releases on GitHub, which an installed game looks for an update in.
            implementation(project(":reroll-adapters:output:github-releases"))
            // The player's stores on GitHub, their tokens in the system's keychain.
            implementation(project(":reroll-adapters:output:github-store"))
            // The rule systems the game is installed with, D&D's among them; never the harness or its fixtures.
            implementation(project(":reroll-app:installed"))
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            // ReRoll's time zone parameter, a kotlinx-datetime type, left to its default here.
            implementation(libs.kotlinx.datetime)
            // A sheet's printed pages drawn once their fonts are read.
            implementation(libs.compose.components.resources)
            // A sheet put on paper as a PDF, and the official sheet's form filled.
            implementation(libs.pdfbox)
        }
        // The preferences' tests pass time with kotlinx.coroutines.test's experimental API.
        jvmTest { languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi") }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            // The preferences' moment of settling, passed in virtual time.
            implementation(libs.kotlinx.coroutines.test)
            // The bundled plugins' manifests, read as YAML to see each is distributed as shipped.
            implementation(libs.snakeyaml.engine.kmp)
        }
    }
}

// The repository, whose plugins holds the D&D adventures and rules the game plays.
val repository: File = rootDir.parentFile

// The Kotlin game's own notices, of the Maven libraries it carries, beside the repository's THIRD_PARTY_NOTICES.md.
val libraryNotices: File = rootDir.resolve("THIRD_PARTY_LIBRARIES.md")

// The content the game ships with: every adventure plugin and the SRD rules they play, never plugins/systems (the old
// game's code). Each is a folder of the repository's plugins, read where it stands when tests run.
val shipped = listOf("plugins/adventures", "plugins/rules/srd52")

// The shipped content copied where the archives take their resources from, under the same folders as the checkout's
// that ./gradlew :reroll-app:desktop:run reads in place, so the installed game reads its copy alike, and beside them the notices of the third-party work the
// game is built from, whose licences ask to be carried with it (Concentus's and the SRD's among them). Only these:
// nothing else of the repository is ever bundled.
val packs = tasks.register<Sync>("packs") {
    shipped.forEach { folder -> from(repository.resolve(folder)) { into("common/$folder") } }
    from(repository.resolve("THIRD_PARTY_NOTICES.md")) { into("common") }
    from(libraryNotices) { into("common") }
    into(layout.buildDirectory.dir("packs"))
}

// The Maven libraries the archives carry, written to kotlin/THIRD_PARTY_LIBRARIES.md from the POMs Gradle resolves:
// each jar on the game's runtime classpath, with the licence its POM names and the link the POM gives to its text.
// Jars only, so a BOM or a multiplatform library's umbrella module, which put nothing on the classpath, are left out,
// and so is compose.desktop.currentOs's module for this OS, a POM alone whose one dependency is the same for every OS:
// the list is the same whichever OS writes it. The game's own modules and Concentus, a module of this build, are not
// Maven libraries; Concentus is in THIRD_PARTY_NOTICES.md.
//   ./gradlew :reroll-app:desktop:notices        rewrite it
//   ./gradlew :reroll-app:desktop:checkNotices   fail if it would change (part of check, so CI runs it)
// The skiko version the native list below and the licence texts About shows were reviewed for.
val reviewedSkiko: File =
    rootDir.resolve("reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/licences/skiko-version.txt")
val aboutLicences: String = reviewedSkiko.parentFile.relativeTo(rootDir).path
val runtimeJars = configurations.named("jvmRuntimeClasspath").flatMap { runtime ->
    // Of Maven modules only, so the game's own modules need not be built first.
    runtime.incoming.artifactView { componentFilter { it is ModuleComponentIdentifier } }.artifacts.resolvedArtifacts
}
val libraries = runtimeJars.map { jars ->
    val ids = jars.map { it.id.componentIdentifier }.filterIsInstance<ModuleComponentIdentifier>().distinct()
    val poms = dependencies.createArtifactResolutionQuery().forComponents(ids)
        .withArtifacts(MavenModule::class.java, MavenPomArtifact::class.java).execute().resolvedComponents
        .mapNotNull { pom ->
            pom.getArtifacts(MavenPomArtifact::class.java).filterIsInstance<ResolvedArtifactResult>().singleOrNull()
                ?.let { pom.id to it.file }
        }.toMap()
    val xpath = javax.xml.xpath.XPathFactory.newInstance().newXPath()
    val read = { file: File -> javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file) }

    // The licences a POM names, or where it names none, those of the parent it names, and so up (dbus-java's modules
    // name theirs only in their parent's).
    fun licencesOf(pom: org.w3c.dom.Document): List<Pair<String, String>> {
        val own = (1..xpath.evaluate("count(/project/licenses/license)", pom).toDouble().toInt()).map { n ->
            xpath.evaluate("/project/licenses/license[$n]/name", pom).trim() to
                xpath.evaluate("/project/licenses/license[$n]/url", pom).trim()
        }
        val parent = listOf("groupId", "artifactId", "version").map { xpath.evaluate("/project/parent/$it", pom).trim() }
        if (own.isNotEmpty() || parent.any(String::isEmpty)) return own
        val (group, module, version) = parent
        val file = dependencies.createArtifactResolutionQuery().forModule(group, module, version)
            .withArtifacts(MavenModule::class.java, MavenPomArtifact::class.java).execute().resolvedComponents
            .flatMap { it.getArtifacts(MavenPomArtifact::class.java) }.filterIsInstance<ResolvedArtifactResult>()
            .singleOrNull()?.file ?: throw GradleException("notices: no POM for $group:$module:$version")
        return licencesOf(read(file))
    }
    val rows = ids.sortedBy { it.displayName }.map { id ->
        val pom = read(poms[id] ?: throw GradleException("notices: no POM for ${id.displayName}"))
        val licences = licencesOf(pom)
        if (licences.isEmpty() || licences.any { (name, _) -> name.isEmpty() }) {
            throw GradleException("notices: ${id.displayName}'s POM names no licence")
        }
        // A licence named with no link is linked to its text where the name is one reviewed here (java-keyring's
        // parent names "BSD-3" alone); any other fails, so a library is never listed without a link.
        val linked = licences.map { (name, url) ->
            name to url.ifEmpty { LICENCE_LINKS[name] ?: throw GradleException("notices: ${id.displayName}'s licence $name has no link") }
        }
        val cell = { text: String -> text.replace("|", "\\|") }
        "| ${id.group}:${id.module} | ${id.version} | ${linked.joinToString("; ") { cell(it.first) }} | " +
            "${linked.joinToString(" ") { cell(it.second) }} |"
    }
    // The native code inside skiko's runtime jar, which no POM describes: Skia and the libraries it builds in, as
    // pinned by the DEPS of the Skia commit skiko's build names (its gradle.properties' dependencies.skia), each seen
    // in the jar's binaries (their version and copyright strings, or their symbols where a binary keeps them).
    // Reviewed for one skiko version, the one the licence texts About shows were taken for, so a new one fails here
    // until someone reviews what it bundles and updates this list, those texts and their version.
    val skiko = ids.single { it.group == "org.jetbrains.skiko" && it.module == "skiko-awt-runtime-all" }.version
    if (skiko != reviewedSkiko.readText().trim()) {
        throw GradleException(
            "notices: skiko is $skiko; review the native libraries it bundles, update the list here and the licence " +
                "texts About shows in $aboutLicences, then write $skiko to ${reviewedSkiko.name}",
        )
    }
    val googlesource = "googlesource.com"
    val natives = listOf(
        Triple(
            "Skia", "BSD-3-Clause",
            "https://github.com/JetBrains/skia/blob/6416302ae5e66d164eb51100efb06c9eee332b99/LICENSE",
        ),
        Triple(
            "ICU, in the binaries and as icudtl.dat", "Unicode-3.0",
            "https://chromium.$googlesource/chromium/deps/icu.git/+/d578f2e8b7bd5938e21cfb6bf15c079e0aa5b738/LICENSE",
        ),
        Triple(
            "HarfBuzz", "MIT-Modern-Variant",
            "https://chromium.$googlesource/external/github.com/harfbuzz/" +
                "harfbuzz.git/+/9cb1fee51069b206effb4736e443b038d230789d/COPYING",
        ),
        Triple(
            "FreeType: portions of this software are copyright © 1996-2026 The FreeType Project (www.freetype.org)",
            "FTL",
            "https://chromium.$googlesource/chromium/src/third_party/freetype2.git/+/" +
                "264b5fbf5b912b39f98d038bf75d39be0a73f21b/LICENSE.TXT",
        ),
        Triple(
            "libpng 1.6.56", "libpng-2.0",
            "https://skia.$googlesource/third_party/libpng.git/+/d5515b5b8be3901aac04e5bd8bd5c89f287bcd33/LICENSE",
        ),
        Triple(
            "zlib 1.3.0.1 (Chromium's)", "Zlib",
            "https://chromium.$googlesource/chromium/src/third_party/zlib/+/" +
                "646b7f569718921d7d4b5b8e22572ff6c76f2596/LICENSE",
        ),
        Triple(
            "libjpeg-turbo 3.1.0: this software is based in part on the work of the Independent JPEG Group",
            "IJG AND BSD-3-Clause AND Zlib",
            "https://chromium.$googlesource/chromium/deps/" +
                "libjpeg_turbo.git/+/e14cbfaa85529d47f9f55b0f104a579c1061f9ad/LICENSE.md",
        ),
        Triple(
            "libwebp", "BSD-3-Clause",
            "https://chromium.$googlesource/webm/libwebp.git/+/845d5476a866141ba35ac133f856fa62f0b7445f/COPYING",
        ),
        Triple(
            "Expat 2.7.4", "MIT",
            "https://chromium.$googlesource/external/github.com/libexpat/libexpat.git/+/" +
                "6154446fccefbf3ca644894f598969113b0c7bcd/expat/COPYING",
        ),
        Triple(
            "Wuffs", "Apache-2.0",
            "https://skia.$googlesource/external/github.com/google/" +
                "wuffs-mirror-release-c.git/+/e3f919ccfe3ef542cfc983a82146070258fb57f8/LICENSE",
        ),
        Triple(
            "Piex", "Apache-2.0",
            "https://android.$googlesource/platform/external/piex.git/+/" +
                "bb217acdca1cc0c16b704669dd6f91a1b509c406/LICENSE",
        ),
        Triple(
            "DNG SDK: this product includes DNG technology under license by Adobe Systems Incorporated",
            "the DNG SDK License Agreement",
            "https://android.$googlesource/platform/external/dng_sdk.git/+/" +
                "dbe0a676450d9b8c71bf00688bb306409b779e90/LICENSE",
        ),
        Triple(
            "Spider Symbol, a font Skia embeds, copyright 2015 Google, in the macOS binaries", "OFL-1.1",
            "https://openfontlicense.org/open-font-license-official-text/",
        ),
    ).map { (component, licence, text) -> "| $component | $licence | $text |" }
    val nativeSection = listOf(
        "",
        "## Native code inside skiko $skiko",
        "",
        "`org.jetbrains.skiko:skiko-awt-runtime-all` carries Skia's native libraries for each OS, built with the " +
            "following, at the commits Skia pins. None ships its licence file, so each links to its text at that " +
            "commit.",
        "",
        "| Component | Licence | Licence text |",
        "| --- | --- | --- |",
    ) + natives
    // The third-party work inside PDFBox's jars, beside its own code: fonts' metrics, glyph lists, a colour profile, a
    // font and Unicode's data files, each seen in the jars and named in their META-INF/LICENSE and NOTICE. Reviewed for
    // one PDFBox version, so a new one fails here until someone reviews what it bundles and updates this list.
    val pdfbox = ids.single { it.group == "org.apache.pdfbox" && it.module == "pdfbox" }.version
    val reviewedPdfbox = "3.0.8"
    if (pdfbox != reviewedPdfbox || ids.any { it.group == "org.apache.pdfbox" && it.version != reviewedPdfbox }) {
        throw GradleException(
            "notices: PDFBox is $pdfbox; review what its jars bundle, update the list here, then the version it was reviewed for",
        )
    }
    val bundled = listOf(
        Triple("pdfbox", "Code of the original PDFBox project, copyright 2002-2007 www.pdfbox.org", "BSD-3-Clause"),
        Triple("pdfbox", "Parts of TwelveMonkeys ImageIO, copyright 2008-2016 Harald Kuhr", "BSD-3-Clause"),
        Triple("pdfbox", "Adobe Font Metrics (AFM) of the 14 standard PDF fonts, copyright Adobe Systems Incorporated", "Adobe's AFM licence"),
        Triple("pdfbox", "The Adobe Glyph List and Zapf Dingbats Glyph List, copyright 1997-2010 Adobe Systems Incorporated", "Adobe's glyph list licence"),
        Triple("pdfbox", "The CMYK ICC profile CGATS001Compat-v2-micro.icc, by Clinton Ingram (Compact-ICC-Profiles)", "CC0-1.0"),
        Triple("pdfbox", "Liberation Sans Regular, copyright 2010 Google Corporation and 2012 Red Hat, Inc.", "OFL-1.1"),
        Triple("pdfbox", "Font Awesome's shapes, kept as coordinates in the code", "CC-BY-4.0"),
        Triple("pdfbox", "BidiMirroring-8.0.0.txt of the Unicode Character Database, copyright 1991-2015 Unicode, Inc.", "Unicode-DFS-2015"),
        Triple("fontbox", "Code of the original FontBox project", "BSD-3-Clause"),
        Triple("fontbox", "Adobe's CMaps for PDF fonts, copyright 1990-2009 Adobe Systems Incorporated", "BSD-3-Clause"),
        Triple("fontbox", "Scripts-15.1.0.txt of the Unicode Character Database, copyright 2023 Unicode, Inc.", "Unicode-3.0"),
    ).map { (jar, component, licence) -> "| org.apache.pdfbox:$jar | $component | $licence |" }
    val bundledSection = listOf(
        "",
        "## Bundled inside pdfbox $pdfbox",
        "",
        "Apache PDFBox's jars carry third-party work beside their own code. Each jar holds the full licence texts and " +
            "notices of what it carries in its `META-INF/LICENSE` and `META-INF/NOTICE`, which the archives carry " +
            "with it.",
        "",
        "| Jar | Component | Licence |",
        "| --- | --- | --- |",
    ) + bundled
    val head = listOf(
        "# Third-party libraries of the Kotlin desktop game",
        "",
        "<!-- Written by `./gradlew :reroll-app:desktop:notices`; " +
            "edit kotlin/reroll-app/desktop/build.gradle.kts, not this file. -->",
        "",
        "Re-roll is licensed under the GNU General Public License, version 3 or later (see `LICENSE`). Its Kotlin " +
            "desktop game's archives carry the following libraries from Maven, the same for every OS they are " +
            "built for. Each licence is as the library's POM names it, with the POM's link to its text; the full " +
            "text of the Apache License 2.0, which nearly all of them use, is in `THIRD_PARTY_NOTICES.md`, which the " +
            "archives carry beside this file. The rest of the third-party work the game carries, Concentus, the " +
            "fonts, the music, sounds and art, and the SRD among it, is in that file too. The Java runtime the " +
            "archives bundle carries its own notices in its `legal` folder.",
        "",
        "| Library | Version | Licence | Licence text |",
        "| --- | --- | --- | --- |",
    )
    (head + rows + nativeSection + bundledSection).joinToString("\n", postfix = "\n")
}

tasks.register("notices") {
    description = "Writes ${libraryNotices.name}, the Maven libraries the archives carry and their licences."
    group = "documentation"
    val text = libraries
    val target = libraryNotices
    doLast { target.writeText(text.get()) }
}

val checkNotices = tasks.register("checkNotices") {
    description = "Fails when ${libraryNotices.name} is not what the notices task would write."
    group = "verification"
    val text = libraries
    val target = libraryNotices
    doLast {
        if (!target.exists() || target.readText().replace("\r\n", "\n") != text.get()) {
            throw GradleException(
                "notices: ${libraryNotices.name} is stale. Run ./gradlew :reroll-app:desktop:notices and commit it.",
            )
        }
    }
}
tasks.named("check") { dependsOn(checkNotices) }

// The desktop game over the shipped D&D adventures: ./gradlew :reroll-app:desktop:run from this folder, or installed from what
// ./gradlew :reroll-app:desktop:createDistributable builds this system's app folder, its Java runtime bundled
// (build/compose/binaries/main/app/). The release zips it on macOS and Windows and tars it on Linux, and no installer
// is built (no targetFormats). It is unsigned: the release notes say how to open it.
compose.desktop {
    application {
        mainClass = "com.yonatankarp.reroll.desktop.MainKt"
        // Skiko loads its native library through System.load, which the JDK warns of unless allowed.
        jvmArgs("--enable-native-access=ALL-UNNAMED")
        // The archives bundle the toolchain's runtime, the JDK the code is built for, whatever JDK runs Gradle.
        javaHome = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(libs.versions.jdk.get().toInt()) }
            .get().metadata.installationPath.asFile.absolutePath
        nativeDistributions {
            packageName = "Re-roll"
            packageVersion = providers.gradleProperty("reroll.version").get()
            description = "A single-player D&D 5.5e game"
            vendor = "Re-roll"
            copyright = "Copyright © 2026 the Re-roll contributors. Licensed under GPL-3.0-or-later."
            licenseFile = repository.resolve("LICENSE")
            appResourcesRootDir = layout.dir(packs.map { it.destinationDir })
            // The runtime's own modules the game needs beyond the base: those suggestRuntimeModules finds (with
            // jdk.security.auth, which dbus-java reads the Linux user's id through to reach the Secret Service), and
            // the update check's HTTPS client with its Ed25519 and elliptic-curve TLS, which it cannot see.
            modules("java.instrument", "jdk.unsupported", "java.net.http", "jdk.security.auth", "jdk.crypto.ec")
            macOS {
                bundleID = "app.re-roll.desktop"
                iconFile = project.file("icons/icon.icns")
                appCategory = "public.app-category.role-playing-games"
            }
            windows {
                iconFile = project.file("icons/icon.ico")
            }
            linux {
                iconFile = project.file("icons/icon.png")
            }
        }
    }
}

// ./gradlew :reroll-app:desktop:run reads the checkout in place, as the installed game reads what it bundles: the shipped
// plugins and, when the checkout has them, the owner's books beside them, which are never bundled.
// Compose registers the task once the project is evaluated, so it is configured as it appears.
tasks.withType<JavaExec>().matching { it.name == "run" }.configureEach {
    systemProperty("reroll.content", repository.path)
}

testsReadRepository(*shipped.toTypedArray())

tasks.withType<Test> {
    // What the archives bundle, so a test can see the notices go with the game.
    inputs.files(packs)
    systemProperty("reroll.bundled", packs.get().destinationDir.path)
    // Where the end-to-end run keeps its pictures, when asked for them: -Preroll.shots=<folder>.
    providers.gradleProperty("reroll.shots").orNull?.let {
        systemProperty("reroll.shots", it)
        // A run asked for pictures always runs, so they are written even when nothing else changed.
        outputs.upToDateWhen { false }
        outputs.cacheIf { false }
    }
}

// The texts of licences a POM names without a link, by the name it gives.
val LICENCE_LINKS = mapOf("BSD-3" to "https://opensource.org/licenses/BSD-3-Clause")
