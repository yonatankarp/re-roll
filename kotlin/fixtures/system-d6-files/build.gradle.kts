plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // The d6 rule system, read through the seams the YAML adapter asks of a rule system, and saved through
            // the one the JSON save format asks of it.
            api(project(":fixtures:system-d6"))
            api(project(":adapters:output:content-yaml"))
            api(project(":adapters:output:save-json"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The tests play the packs at the application's BoundTable and save and load them through its use cases.
            implementation(project(":application"))
            // The random bot plays the packs, and its runs are compared with those recorded.
            implementation(project(":adapters:input:bot"))
        }
        // The black-box cases are JSON, which the YAML reader reads as it is.
        jvmTest.dependencies { implementation(libs.snakeyaml.engine.kmp) }
    }
}

// The d6 fixture packs, which the tests open and play as they ship, and the black-box cases and the bot's runs
// recorded from them.
val repository: File = rootDir.parentFile
val read = listOf("tests/fixtures/rules", "tests/fixtures/adventures", "kotlin/testing/blackbox/cases/d6", "kotlin/testing/bot")

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("reroll.repository", repository.path)
    read.forEach { inputs.dir(repository.resolve(it)) }
}
