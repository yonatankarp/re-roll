import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation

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

// Each described module's project dependencies of main code, from Gradle's own model rather than the build file's text,
// so a dependency added in any form (project(…), findProject(…), a variable) is seen. Main code is what a main
// compilation compiles and runs against: each Kotlin Multiplatform target's "main" compilation, or else the main source
// set of a Java or Kotlin/JVM module. Their classpaths' declared dependencies are read, those of the configurations they
// extend included, without resolving anything; a module with neither fails the build rather than reading as no edges.
val moduleOfPath = rootProject.allprojects.associate { it.path to it.projectDir.relativeTo(rootDir).invariantSeparatorsPath }
val mainEdges = provider {
    described.associate { module ->
        val classpaths = module.extensions.findByType<KotlinMultiplatformExtension>()?.targets.orEmpty()
            .flatMap { it.compilations }
            .filter { it.name == KotlinCompilation.MAIN_COMPILATION_NAME }
            .flatMap { listOfNotNull(it.compileDependencyConfigurationName, it.runtimeDependencyConfigurationName) }
            .ifEmpty {
                val main = module.extensions.findByType<JavaPluginExtension>()?.sourceSets?.findByName("main")
                    ?: throw GradleException("${module.path} has no main Kotlin compilation or Java source set to read")
                listOf(main.compileClasspathConfigurationName, main.runtimeClasspathConfigurationName)
            }
        moduleOfPath.getValue(module.path) to classpaths.flatMap { name ->
            module.configurations.getByName(name).allDependencies.withType<ProjectDependency>().map { moduleOfPath.getValue(it.path) }
        }.toSortedSet()
    }.toSortedMap()
}
val edgesFile = layout.buildDirectory.file("architecture/module-edges.txt")
val moduleEdges = tasks.register("moduleEdges") {
    description = "Writes each module's project dependencies of main code, as Gradle's model holds them, for the rules test."
    inputs.property("edges", mainEdges.map { it.toString() })
    outputs.file(edgesFile)
    val edges = mainEdges
    val file = edgesFile
    doLast {
        file.get().asFile.writeText(edges.get().entries.joinToString("") { (module, to) -> "$module=${to.joinToString(",")}\n" })
    }
}

tasks.test {
    useJUnitPlatform()
    systemProperty("architecture.root", rootDir.path)
    systemProperty("architecture.modules", modules)
    systemProperty("architecture.edges", edgesFile.get().asFile.path)
    inputs.files(moduleEdges)
    // The drift and rules tests read these, so a hand edit to a page or an import that changes no class reruns them.
    inputs.dir(docs)
    described.forEach { inputs.dir(it.projectDir.resolve("src")) }
}
