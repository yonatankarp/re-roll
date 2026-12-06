plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        // The plugin's one dependency: the seam it implements.
        commonMain.dependencies { api(project(":domain:kernel")) }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
