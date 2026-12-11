import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.maven.MavenModule
import org.gradle.maven.MavenPomArtifact
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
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
            // The rule systems the game is installed with, D&D's among them; never the harness or its fixtures.
            implementation(project(":reroll-app:installed"))
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
            // The preferences' moment of settling, passed in virtual time.
            implementation(libs.kotlinx.coroutines.test)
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

// The shipped content copied where the installers take their resources from, under the same folders, so the installed
// game and ./gradlew :reroll-app:desktop:run read them alike, and beside them the notices of the third-party work the
// game is built from, whose licences ask to be carried with it (Concentus's and the SRD's among them). Only these:
// nothing else of the repository is ever bundled.
val packs = tasks.register<Sync>("packs") {
    shipped.forEach { folder -> from(repository.resolve(folder)) { into("common/$folder") } }
    from(repository.resolve("THIRD_PARTY_NOTICES.md")) { into("common") }
    from(libraryNotices) { into("common") }
    into(layout.buildDirectory.dir("packs"))
}

// The Maven libraries the installers carry, written to kotlin/THIRD_PARTY_LIBRARIES.md from the POMs Gradle resolves:
// each jar on the game's runtime classpath, with the licence its POM names and the link the POM gives to its text.
// Jars only, so a BOM or a multiplatform library's umbrella module, which put nothing on the classpath, are left out,
// and so is compose.desktop.currentOs's module for this OS, a POM alone whose one dependency is the same for every OS:
// the list is the same whichever OS writes it. The game's own modules and Concentus, a module of this build, are not
// Maven libraries; Concentus is in THIRD_PARTY_NOTICES.md.
//   ./gradlew :reroll-app:desktop:notices        rewrite it
//   ./gradlew :reroll-app:desktop:checkNotices   fail if it would change (part of check, so CI runs it)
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
    val rows = ids.sortedBy { it.displayName }.map { id ->
        val pom = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(poms[id] ?: throw GradleException("notices: no POM for ${id.displayName}"))
        // shortcut: a licence only a parent POM names fails here; follow <parent> when a library first needs it.
        val licences = (1..xpath.evaluate("count(/project/licenses/license)", pom).toDouble().toInt()).map { n ->
            xpath.evaluate("/project/licenses/license[$n]/name", pom).trim() to
                xpath.evaluate("/project/licenses/license[$n]/url", pom).trim()
        }
        if (licences.isEmpty() || licences.any { (name, _) -> name.isEmpty() }) {
            throw GradleException("notices: ${id.displayName}'s POM names no licence")
        }
        val cell = { text: String -> text.replace("|", "\\|") }
        "| ${id.group}:${id.module} | ${id.version} | ${licences.joinToString("; ") { cell(it.first) }} | " +
            "${licences.joinToString(" ") { cell(it.second) }} |"
    }
    val head = listOf(
        "# Third-party libraries of the Kotlin desktop game",
        "",
        "<!-- Written by `./gradlew :reroll-app:desktop:notices`; edit kotlin/reroll-app/desktop/build.gradle.kts, not this file. -->",
        "",
        "Re-roll is licensed under the GNU General Public License, version 3 or later (see `LICENSE`). Its Kotlin desktop " +
            "game's installers carry the following libraries from Maven, the same for every OS they are built for. Each " +
            "licence is as the library's POM names it, with the POM's link to its text. The rest of the third-party work " +
            "the game carries, Concentus, the fonts, the music, sounds and art, and the SRD among it, is in the " +
            "repository's `THIRD_PARTY_NOTICES.md`, which the installers carry beside this file. The Java runtime the installers bundle carries its own notices in " +
            "its `legal` folder.",
        "",
        "| Library | Version | Licence | Licence text |",
        "| --- | --- | --- | --- |",
    )
    (head + rows).joinToString("\n", postfix = "\n")
}

tasks.register("notices") {
    description = "Writes ${libraryNotices.name}, the Maven libraries the installers carry and their licences."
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
            throw GradleException("notices: ${libraryNotices.name} is stale. Run ./gradlew :reroll-app:desktop:notices and commit it.")
        }
    }
}
tasks.named("check") { dependsOn(checkNotices) }

// The desktop game over the shipped D&D adventures: ./gradlew :reroll-app:desktop:run from this folder, or installed from what
// ./gradlew :reroll-app:desktop:packageDistributionForCurrentOS builds for this system (a DMG on macOS, an MSI on Windows,
// a DEB and an RPM on Linux). Each is unsigned: the release notes say how to open one.
compose.desktop {
    application {
        mainClass = "com.yonatankarp.reroll.desktop.MainKt"
        // Skiko loads its native library through System.load, which the JDK warns of unless allowed.
        jvmArgs("--enable-native-access=ALL-UNNAMED")
        // The installers bundle the toolchain's runtime, the JDK the code is built for, whatever JDK runs Gradle.
        javaHome = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(libs.versions.jdk.get().toInt()) }
            .get().metadata.installationPath.asFile.absolutePath
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "Re-roll"
            packageVersion = providers.gradleProperty("reroll.version").get()
            description = "A single-player D&D 5.5e game"
            vendor = "Re-roll"
            copyright = "Copyright © 2026 the Re-roll contributors. Licensed under GPL-3.0-or-later."
            licenseFile = repository.resolve("LICENSE")
            appResourcesRootDir = layout.dir(packs.map { it.destinationDir })
            // The runtime's own modules the game needs beyond the base: those suggestRuntimeModules finds, and the
            // update check's HTTPS client with its Ed25519 and elliptic-curve TLS, which it cannot see.
            modules("java.instrument", "jdk.unsupported", "java.net.http", "jdk.crypto.ec")
            macOS {
                bundleID = "app.re-roll.desktop"
                iconFile = project.file("icons/icon.icns")
                appCategory = "public.app-category.role-playing-games"
            }
            windows {
                iconFile = project.file("icons/icon.ico")
                // The same for every version, so a new MSI replaces the one installed instead of sitting beside it.
                upgradeUuid = "1F23D5D7-B307-45CB-850D-135C290522D7"
                // Installed for the player alone, so neither installing nor updating asks for an administrator.
                perUserInstall = true
                menu = true
                shortcut = true
            }
            linux {
                packageName = "re-roll"
                iconFile = project.file("icons/icon.png")
                appCategory = "Game"
                menuGroup = "Game"
            }
        }
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("reroll.repository", repository.path)
    shipped.forEach { inputs.dir(repository.resolve(it)) }
    // What the installers bundle, so a test can see the notices go with the game.
    inputs.files(packs)
    systemProperty("reroll.bundled", packs.get().destinationDir.path)
    // Where the end-to-end run keeps its pictures, when asked for them: -Preroll.shots=<folder>.
    providers.gradleProperty("reroll.shots").orNull?.let { systemProperty("reroll.shots", it) }
}
