plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        // The use cases implement the ports. Only a composition root (app/) depends on this module in main code.
        commonMain.dependencies { api(project(":application:port")) }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The fixture rule system, so the use cases are tested over a real run. Main code names no rule system.
            implementation(project(":fixtures:system-d6"))
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
