plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// The D&D rules' own test fixtures for their SRD content, pregens and replayed fights, shared with these tests as
// sources, so a save is made of the very runs the rules are tested on, and what is read of the shipped files is compared
// with the content the rules are tested on. The rules' tests stay theirs, and of the fixtures that play the rules
// (system and state) only those listed are shared, since the others reach into their internals.
val dndFixtures: File = rootDir.resolve("reroll-plugins/dnd/src/commonTest/kotlin")
val playing = listOf("system", "state").map { "com/yonatankarp/reroll/dnd/$it/" }
val sharedPlaying = listOf(
    "system/CreationFixture.kt", "system/FightFixture.kt", "system/ReplayFixture.kt", "system/RunFixture.kt",
    "system/ShippedFightReplays.kt", "system/FighterFightReplays.kt", "system/RogueFightReplays.kt", "system/SrdItems.kt",
    "system/SrdPregens.kt",
).map { "com/yonatankarp/reroll/dnd/$it" }

fun shared(path: String): Boolean =
    !path.endsWith("Test.kt") && (playing.none { path.startsWith(it) } || path in sharedPlaying)

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // The D&D rule system, read through the seams the YAML adapter asks of a rule system, and stored through
            // the one every save format asks of it, in no encoding.
            api(project(":reroll-plugins:dnd"))
            api(project(":reroll-adapters:output:content-yaml"))
            api(project(":reroll-adapters:output:save"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The golden save is the JSON a D&D save is written as, so the tests write and read it through the JSON
            // format; the module itself never names it.
            implementation(project(":reroll-adapters:output:save-json"))
            implementation(libs.kotlinx.serialization.json)
        }
        jvmTest {
            kotlin.srcDir(dndFixtures)
            kotlin.include { it.isDirectory || !it.file.startsWith(dndFixtures) || shared(it.relativePath.pathString) }
        }
    }
}

// The shipped plugins, whose content the tests read as it ships.
val repository: File = rootDir.parentFile
val shipped = listOf("plugins/rules", "plugins/adventures")

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("reroll.repository", repository.path)
    shipped.forEach { inputs.dir(repository.resolve(it)) }
}
