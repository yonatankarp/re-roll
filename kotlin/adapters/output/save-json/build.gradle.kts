plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // What is written is the run's save, through the application's ports SaveFormat and SaveStore. Only the
            // ports are read, never the use cases. A rule system writes its own classes as JSON objects, so the JSON
            // tree is part of the seam it implements.
            api(project(":application:port"))
            api(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The tests save and load through the use cases, at a BoundTable of a rule system of their own.
            implementation(project(":application:usecase"))
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
