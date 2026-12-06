plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // What is read is the kernel's: plugin manifests. ContentSource, the application's port this adapter is
            // to implement, arrives with the adventures it opens.
            api(project(":domain:kernel"))
            implementation(libs.snakeyaml.engine.kmp)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        // The fixture rule system, which a run of scanned plugins is chosen for. Main code names no rule system.
        jvmTest.dependencies { implementation(project(":testing:system-d6")) }
    }
}

// The repository's shipped plugins, which the tests scan as they are.
val repository: File = rootDir.parentFile
val shipped = listOf("plugins/rules", "plugins/adventures", "tests/fixtures/rules", "tests/fixtures/adventures")

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("reroll.repository", repository.path)
    shipped.forEach { inputs.dir(repository.resolve(it)) }
}
