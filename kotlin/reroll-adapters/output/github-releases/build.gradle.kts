plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // Where the game's releases live, through the application's port ReleaseSource. Only the ports are read,
            // never the use cases. latest.json is read with the JSON library's tree, which is no part of the port.
            api(project(":reroll-application:port"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
