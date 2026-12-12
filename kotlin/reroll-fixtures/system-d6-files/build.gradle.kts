plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // The d6 rule system, read through the seams the YAML adapter asks of a rule system, stored through the
            // one every save format asks of it, in no encoding, and shown through the application's view of a system.
            api(project(":reroll-fixtures:system-d6"))
            api(project(":reroll-adapters:output:content-yaml"))
            api(project(":reroll-adapters:output:save"))
            api(project(":reroll-application:port"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The tests play the packs at the application's BoundTable and save and load them through its use cases.
            implementation(project(":reroll-application:usecase"))
            // The tests save the packs' runs as JSON, and compare what is written with the JSON it should be.
            implementation(project(":reroll-adapters:output:save-json"))
            implementation(libs.kotlinx.serialization.json)
            // The random bot plays the packs, and its runs are compared with those recorded.
            implementation(project(":reroll-adapters:input:bot"))
            // The fakes several modules' tests share.
            implementation(project(":reroll-fixtures:test-kit"))
        }
    }
}

// The d6 fixture packs, which the tests open and play as they ship, and the bot's runs recorded from them.
val repository: File = rootDir.parentFile
val read = listOf("kotlin/testing/d6/rules", "kotlin/testing/d6/adventures", "kotlin/testing/bot")

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("reroll.repository", repository.path)
    read.forEach { inputs.dir(repository.resolve(it)) }
}
