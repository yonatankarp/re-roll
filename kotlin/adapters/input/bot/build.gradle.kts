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
            api(project(":application"))
        }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
