import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation

plugins {
    id("reroll.kotlin-jvm")
}

// Every other module with a build file is described, so a module added to settings.gradle.kts needs no change here.
val described = rootProject.subprojects.filter { it != project && it.buildFile.exists() }
val modules = described.joinToString(",") { it.projectDir.relativeTo(rootDir).invariantSeparatorsPath }
val docs = rootDir.resolve("docs")

dependencies {
    described.forEach { implementation(project(it.path)) }
    implementation(libs.kotlin.reflect)
}

tasks.register<JavaExec>("generate") {
    description = "Writes docs/classes and the generated parts of docs/architecture.md."
    group = "documentation"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.tools.architecture.MainKt"
    args(rootDir.path, modules)
}

// Each described module's main code as Gradle's own model holds it, rather than as the build file's text: what each Kotlin
// Multiplatform target's "main" compilation, or else a Java or Kotlin JVM module's main source set, compiles and runs
// against. Read are the project dependencies declared on those classpaths, those of the configurations they extend
// included, however they are spelled (project(…), findProject(…), a variable), without resolving anything, and the
// Kotlin or Java source directories compiled. A dependency added another way (withDependencies, a dependency substitution, files() or a task
// output of another module) is not seen; review holds those. A module with no main code to read fails the build rather
// than reading as nothing.
// shortcut: no module has a runtime-only project dependency, so no test shows the runtime classpaths are read; give the
// rules test a known edge of one when a module first has it.
val moduleOfPath = rootProject.allprojects.associate { it.path to it.projectDir.relativeTo(rootDir).invariantSeparatorsPath }
val mainCode = provider {
    described.associate { module ->
        val compilations = module.extensions.findByType<KotlinMultiplatformExtension>()?.targets.orEmpty()
            .flatMap { it.compilations }
            .filter { it.name == KotlinCompilation.MAIN_COMPILATION_NAME }
        val java = module.extensions.findByType<JavaPluginExtension>()?.sourceSets?.findByName("main")
        val (classpaths, sources) = when {
            compilations.isNotEmpty() -> compilations.flatMap {
                listOfNotNull(it.compileDependencyConfigurationName, it.runtimeDependencyConfigurationName)
            } to compilations.flatMap { compilation -> compilation.allKotlinSourceSets.flatMap { it.kotlin.srcDirs } }
            java != null -> listOf(java.compileClasspathConfigurationName, java.runtimeClasspathConfigurationName) to
                java.java.srcDirs + module.extensions.findByType<KotlinJvmProjectExtension>()?.sourceSets?.findByName("main")
                    ?.kotlin?.srcDirs.orEmpty()
            else -> throw GradleException("${module.path} has no main Kotlin compilation or Java source set to read")
        }
        val edges = classpaths.flatMap { name ->
            module.configurations.getByName(name).allDependencies.withType<ProjectDependency>().map { moduleOfPath.getValue(it.path) }
        }
        moduleOfPath.getValue(module.path) to listOf(
            edges.toSortedSet(),
            sources.map { it.normalize().relativeTo(rootDir).invariantSeparatorsPath }.toSortedSet(),
        )
    }.toSortedMap()
}
val edgesFile = layout.buildDirectory.file("architecture/module-edges.txt")
val sourcesFile = layout.buildDirectory.file("architecture/main-sources.txt")
val moduleEdges = tasks.register("moduleEdges") {
    description = "Writes each module's project dependencies and source directories of main code, as Gradle's model holds them, for the rules test."
    inputs.property("main code", mainCode.map { it.toString() })
    outputs.files(edgesFile, sourcesFile)
    val main = mainCode
    val files = listOf(edgesFile, sourcesFile)
    doLast {
        files.forEachIndexed { index, file ->
            file.get().asFile.writeText(main.get().entries.joinToString("") { (module, read) -> "$module=${read[index].joinToString(",")}\n" })
        }
    }
}

tasks.test {
    systemProperty("architecture.root", rootDir.path)
    systemProperty("architecture.modules", modules)
    systemProperty("architecture.edges", edgesFile.get().asFile.path)
    systemProperty("architecture.sources", sourcesFile.get().asFile.path)
    inputs.files(moduleEdges)
    // The drift and rules tests read these, so a hand edit to a page or an import that changes no class reruns them.
    inputs.dir(docs)
    described.forEach { inputs.dir(it.projectDir.resolve("src")) }
    // The build's scripts are read for an opt-in only the use cases may take, every one buildScripts reads, and
    // build-logic's Kotlin with them.
    inputs.files(
        fileTree(rootDir) {
            include("**/*.gradle.kts", "**/*.gradle", "**/gradle.properties", "build-logic/**")
            exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**", "books/**", ".claude/**")
        },
    )
}
