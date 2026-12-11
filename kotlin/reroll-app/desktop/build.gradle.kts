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

// The content the game ships with: every adventure plugin and the SRD rules they play, never plugins/systems (the old
// game's code). Each is a folder of the repository's plugins, read where it stands when tests run.
val shipped = listOf("plugins/adventures", "plugins/rules/srd52")

// The shipped content copied where the installers take their resources from, under the same folders as the checkout's
// that ./gradlew :reroll-app:desktop:run reads in place, so the installed game reads its copy alike, and beside them the notices of the third-party work the
// game is built from, whose licences ask to be carried with it (Concentus's and the SRD's among them). Only these:
// nothing else of the repository is ever bundled.
val packs = tasks.register<Sync>("packs") {
    shipped.forEach { folder -> from(repository.resolve(folder)) { into("common/$folder") } }
    from(repository.resolve("THIRD_PARTY_NOTICES.md")) { into("common") }
    into(layout.buildDirectory.dir("packs"))
}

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

// ./gradlew :reroll-app:desktop:run reads the checkout in place, as the installed game reads what it bundles: the shipped
// plugins and, when the checkout has them, the owner's books beside them, which are never bundled.
// Compose registers the task once the project is evaluated, so it is configured as it appears.
tasks.withType<JavaExec>().matching { it.name == "run" }.configureEach {
    systemProperty("reroll.content", repository.path)
}

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("reroll.repository", repository.path)
    shipped.forEach { inputs.dir(repository.resolve(it)) }
    // What the installers bundle, so a test can see the notices go with the game.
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
