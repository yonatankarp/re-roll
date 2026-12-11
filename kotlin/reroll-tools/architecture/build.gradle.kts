plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}

// Every other module with a build file is described, so a module added to settings.gradle.kts needs no change here.
val described = rootProject.subprojects.filter { it != project && it.buildFile.exists() }
val modules = described.joinToString(",") { it.projectDir.relativeTo(rootDir).invariantSeparatorsPath }
val docs = rootDir.resolve("docs")

dependencies {
    described.forEach { implementation(project(it.path)) }
    implementation(libs.kotlin.reflect)
    testImplementation(kotlin("test"))
}

tasks.register<JavaExec>("generate") {
    description = "Writes docs/classes and the generated parts of docs/architecture.md."
    group = "documentation"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.tools.architecture.MainKt"
    args(rootDir.path, modules)
}

tasks.test {
    useJUnitPlatform()
    systemProperty("architecture.root", rootDir.path)
    systemProperty("architecture.modules", modules)
    // The drift and rules tests read these, so a hand edit to a page, an import that changes no class or a dependency
    // in a build file reruns them.
    inputs.dir(docs)
    described.forEach {
        inputs.dir(it.projectDir.resolve("src"))
        inputs.file(it.buildFile)
    }
}
