plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        // The ports: what a driver may call and what the application needs from outside. Every adapter depends on
        // this module, and none on the use cases, so the compiler keeps the adapters off them.
        commonMain.dependencies { api(project(":reroll-domain:run")) }
    }
}
