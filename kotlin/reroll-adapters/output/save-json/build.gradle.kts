plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // What is written is the run's save, through the application's ports SaveFormat and SaveStore. Only the
            // ports are read, never the use cases. A save is stored as the save adapter's records, which this module
            // encodes as JSON; a rule system writes its own things to those records, so that module is part of the
            // seam it implements, and the JSON library is no part of it.
            api(project(":reroll-application:port"))
            api(project(":reroll-adapters:output:save"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The tests save and load through the use cases, at a BoundTable of a rule system of their own.
            implementation(project(":reroll-application:usecase"))
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
