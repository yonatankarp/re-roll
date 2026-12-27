plugins {
    id("reroll.compose")
    // The navigation library's typed routes are @Serializable classes.
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.roborazzi)
}

kotlin {
    // Every line of the UI is shared code in commonMain. The desktop is the JVM target (the convention's); Android is
    // compiled as a check that nothing desktop-only creeps in. An iOS target is added beside them, with no file moved.
    android {
        namespace = "com.yonatankarp.reroll.ui"
        // Compose Multiplatform 1.13 compiles against Android 37.1; 24 is the oldest Android it runs on.
        compileSdk {
            version = release(libs.versions.android.compileSdk.major.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdk.minor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    sourceSets {
        commonMain.dependencies {
            // The UI drives the game through the application's use cases, and reads only their ports.
            api(project(":reroll-application:port"))
            // The shelf's holder lists off the drawing thread and publishes its state as a StateFlow.
            implementation(libs.kotlinx.coroutines.core)
            // When a save was kept, as a date in the player's time zone once it is a week old.
            implementation(libs.kotlinx.datetime)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.material3.adaptive)
            implementation(libs.navigation.compose)
            // Each screen's holder is a ViewModel kept by its navigation entry, so it outlives a recreation and the back stack.
            implementation(libs.lifecycle.viewmodel.compose)
            // The platform's back (a gesture, the Back button, Esc on desktop), which a drawer answers before the screens.
            implementation(libs.navigationevent.compose)
        }
        // The desktop decodes the game's Ogg Opus sounds with Concentus, vendored as a third-party module.
        jvmMain.dependencies { implementation(project(":third-party:concentus")) }
        // The tests drive the holders' coroutines in virtual time, with kotlinx.coroutines.test's experimental API.
        jvmTest { languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi") }
        jvmTest.dependencies {
            // The real use cases over fake ports: ContentSource, PictureSource. Main code reads the ports alone.
            implementation(project(":reroll-application:usecase"))
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.roborazzi.compose.desktop)
            // The views recorded for D&D's screens are JSON, read into what a session shows.
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

compose.resources {
    // Outside every package a main source declares, so the generated accessors give the package graph no edge.
    packageOfResClass = "com.yonatankarp.reroll.ui.look.resources"
}

// The shipped adventures' covers, and four of the old road's paintings, its battle map and its goblins' tokens, which the
// tests draw as a picture source would read them, the D&D views recorded, and the UI's own code, which a test holds to
// taking its look from the theme.
val covers = listOf("goblin-ambush", "haunted-house").map { "plugins/adventures/$it/assets/cover.webp" } +
    listOf("road", "safe-road", "camp", "fight", "road-map", "goblin-warrior", "goblin-chief").map { "plugins/adventures/goblin-ambush/assets/$it.webp" }
testsReadRepository(*covers.toTypedArray(), "kotlin/testing/dnd-views", "kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin")

tasks.withType<Test> {
    // The bar's keys are tested with the X key code a key event carries, which only the toolkit itself can set.
    jvmArgs("--add-opens=java.desktop/java.awt.event=ALL-UNNAMED")
    // The screenshots CI compares with, so a changed one reruns the tests instead of taking the build cache's verdict.
    inputs.dir("src/jvmTest/screenshots").withPathSensitivity(PathSensitivity.RELATIVE)
}

// The Android compile check runs with every check, though Android has no tests of its own.
tasks.named("check") { dependsOn("compileAndroidMain") }

// The toolchain's JDK would otherwise sit on the Android compile's classpath beside android.jar, and let desktop Java
// (AWT, Swing, Java sound) through; Android compiles against android.jar alone.
tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>("compileAndroidMain") { compilerOptions.noJdk = true }
