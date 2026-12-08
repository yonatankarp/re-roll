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
            implementation(project(":adapters:input:ui-compose"))
            implementation(project(":application:usecase"))
            implementation(project(":adapters:output:content-yaml"))
            // The player's saves, kept as files.
            implementation(project(":adapters:output:save-json"))
            // shortcut: the d6 packs are the only adventures that play yet, so their wiring is borrowed from the
            // harness; the game that ships installs its own rule system here once D&D plays.
            implementation(project(":app:headless"))
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
        }
    }
}

// The repository, whose tests/fixtures holds the d6 packs the game plays.
val repository: File = rootDir.parentFile

// The desktop game over the d6 packs: ./gradlew :app:desktop:run from this folder.
compose.desktop {
    application {
        mainClass = "com.yonatankarp.reroll.desktop.MainKt"
        args(repository.path)
        // Skiko loads its native library through System.load, which the JDK warns of unless allowed.
        jvmArgs("--enable-native-access=ALL-UNNAMED")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("reroll.repository", repository.path)
    inputs.dir(repository.resolve("tests/fixtures"))
    // Where the end-to-end run keeps its pictures, when asked for them: -Preroll.shots=<folder>.
    providers.gradleProperty("reroll.shots").orNull?.let { systemProperty("reroll.shots", it) }
}
