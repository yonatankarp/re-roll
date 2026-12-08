plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies { api(project(":reroll-domain:kernel")) }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The fixture rule system, so the story is tested against a real one. Main code sees the kernel only.
            implementation(project(":reroll-fixtures:system-d6"))
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
