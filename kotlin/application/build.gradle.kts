plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies { api(project(":domain:run")) }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The fixture rule system, so the use cases are tested over a real run. Main code names no rule system.
            implementation(project(":fixtures:system-d6"))
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
