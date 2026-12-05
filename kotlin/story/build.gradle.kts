plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies { api(project(":kernel")) }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
