plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // The bot drives runs through the application's use cases, StartRun, AnswerDecision and ReplayRun, and
            // gives StartRun its seeds through the SeedSource port. Only the ports are read, never the use cases.
            api(project(":reroll-application:port"))
            // The command line writes a run's inputs and where runs stopped as JSON, as the old command line did.
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The fakes several modules' tests share.
            implementation(project(":reroll-fixtures:test-kit"))
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
