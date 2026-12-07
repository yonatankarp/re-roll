plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// The D&D rules' own test fixtures for their SRD content, pregens and fights, shared with these tests as sources, so
// what is shown is shown of the very runs the rules are tested on. Of the fixtures that play the rules (system and
// state) only those listed are shared, since the others reach into their internals.
val dndFixtures: File = rootDir.resolve("plugins/dnd/src/commonTest/kotlin")
val playing = listOf("system", "state").map { "com/yonatankarp/reroll/dnd/$it/" }
val sharedPlaying = listOf(
    "system/CreationFixture.kt", "system/FightFixture.kt", "system/RunFixture.kt", "system/SrdItems.kt",
    "system/SrdPregens.kt",
).map { "com/yonatankarp/reroll/dnd/$it" }

fun shared(path: String): Boolean =
    !path.endsWith("Test.kt") && (playing.none { path.startsWith(it) } || path in sharedPlaying)

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // The D&D rule system, shown through the view the application asks of every rule system.
            api(project(":plugins:dnd"))
            api(project(":application:port"))
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        jvmTest {
            kotlin.srcDir(dndFixtures)
            kotlin.include { it.isDirectory || !it.file.startsWith(dndFixtures) || shared(it.relativePath.pathString) }
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
