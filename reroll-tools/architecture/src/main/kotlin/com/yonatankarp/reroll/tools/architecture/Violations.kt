package com.yonatankarp.reroll.tools.architecture

import java.io.File

/**
 * Each architecture rule [modules] under [root] break, in their main code ([PackageGraph]), in the build's scripts
 * ([buildScriptOptIns], every one under [root]: [buildScripts]) and in their main code as Gradle's model holds it,
 * which the `moduleEdges` task writes: the project dependencies to [edges] ([ModuleGraph]) and the source directories to
 * [sources] ([MainSources]); none when they keep every rule.
 */
fun violations(root: File, modules: List<String>, edges: File, sources: File): List<String> =
    packageGraph(root, modules).violations + buildScriptOptIns(buildScripts(root)) + unreadable(root) +
        gradleModelViolations(modules, moduleLists(edges.readText()), moduleLists(sources.readText()))

/**
 * Every script under [root] Gradle may read for the build, by its path under [root]: the settings, the root's and each
 * module's build script (Kotlin or Groovy), and `gradle.properties`, convention plugins in `buildSrc` or `build-logic`
 * among them, and the Kotlin of [BUILD_LOGIC], the one build the settings may include; what a build writes (`build`,
 * `.gradle`, `.kotlin`) is not read.
 */
fun buildScripts(root: File): Map<String, String> = root.walkTopDown()
    .onEnter { it.walked(root) }
    .filter { it.isFile && (isScript(it.name) || it.extension == "kt" && it.startsWith(root.resolve(BUILD_LOGIC))) }
    .associate { it.relativeTo(root).invariantSeparatorsPath to it.readText() }

/** Whether a file named [name] is a script Gradle reads: a Kotlin or Groovy script, or `gradle.properties`. */
private fun isScript(name: String) = name.endsWith(".gradle.kts") || name.endsWith(".gradle") || name == "gradle.properties"

/** The one included build, of the build's convention plugins, whose scripts and Kotlin [buildScripts] reads. */
const val BUILD_LOGIC = "build-logic"

/** The root's settings including [BUILD_LOGIC], the one `includeBuild` allowed, once. */
private const val INCLUDES_BUILD_LOGIC = "includeBuild(\"$BUILD_LOGIC\")"

/**
 * What under [root] the opt-in rules could not read, refused: a Java source in main code, which the compiler holds to
 * no opt-in, but the vendored top-level `third-party/`, which depends on none of ours; build logic in code, which
 * [buildScripts] does not read: a `buildSrc` folder holding files, a file in [BUILD_LOGIC] that is neither Kotlin nor a
 * script, or any build included but the root settings' one of [BUILD_LOGIC]; and a script applied by anything but a
 * plain path inside [root], which the walk would not reach.
 */
fun unreadable(root: File): List<String> {
    val java = root.walkTopDown().onEnter { it.walked(root) && it != root.resolve("third-party") }
        .map { it.relativeTo(root).invariantSeparatorsPath }
        .filter { it.endsWith(".java") && mainSource.containsMatchIn(it) }.sorted().toList()
    val written = { folder: String -> root.resolve(folder).walkTopDown().onEnter { it.walked(root) }.filter { it.isFile } }
    val logic = listOf("buildSrc").filter { written(it).any() } +
        written(BUILD_LOGIC).filter { !isScript(it.name) && it.extension != "kt" }.map { it.relativeTo(root).invariantSeparatorsPath }.sorted() +
        buildScripts(root).filter { (path, text) ->
            val code = uncommented(text)
            "includeBuild" in if (path == "settings.gradle.kts") code.replaceFirst(INCLUDES_BUILD_LOGIC, "") else code
        }.keys.sorted().map { "$it -> includeBuild" }
    return listOfNotNull(
        java.takeIf { it.isNotEmpty() }?.let { "Main code is Kotlin, whose compiler holds it to the opt-in; Java is held to none: " + it.joinToString("; ") },
        logic.takeIf { it.isNotEmpty() }?.let { "Build logic in code is $BUILD_LOGIC's alone, its Kotlin and scripts, which the check reads for the opt-in: " + it.joinToString("; ") },
        appliedFromOutside(root).takeIf { it.isNotEmpty() }?.let { "A script applies only scripts inside the build, by a plain path: " + it.joinToString("; ") },
    )
}

/** Where a script applies another: `apply(from = …)` or Groovy's `apply from: …`, up to the end of the line. */
private val applied = Regex("""\bapply\s*\(?\s*from\s*[=:]\s*([^\n]*)""")

/** A plain path in quotes, as the start of what [applied] reads. */
private val plainPath = Regex("""^(["'])([^"'$]*)\1""")

/** Each `path -> from` of a script under [root] applying one by anything but a plain path that stays inside [root]. */
private fun appliedFromOutside(root: File): List<String> = buildScripts(root).flatMap { (path, text) ->
    applied.findAll(uncommented(text)).map { it.groupValues[1].trim() }.filter { from ->
        val plain = plainPath.find(from)?.groupValues?.get(2)
        plain == null || "://" in plain || !root.resolve(path).parentFile.resolve(plain).normalize().startsWith(root.normalize())
    }.map { "$path -> $it" }
}.sorted()

/** A main source set's folder: `src/main` or `src/<target>Main`. */
private val mainSource = Regex("""(^|/)src/(main|\w+Main)/""")

/** The folders a build writes, which hold no script of its own. */
private val WRITTEN = setOf("build", ".gradle", ".kotlin")

// At the root, folders that are not the build: git's, the private books repository and .claude/'s worktrees.
private val NOT_THE_BUILD = listOf(".git", "books", ".claude")

/** Whether a walk under [root] enters this folder: never what a build writes, nor one of [NOT_THE_BUILD]. */
private fun File.walked(root: File) = name !in WRITTEN && NOT_THE_BUILD.none { this == root.resolve(it) }

/**
 * Each architecture rule [modules] break in their main code as Gradle's model holds it: what was read missing a module
 * or holding one that is not ([unread]), each module's project [dependencies] ([ModuleGraph]) and its source
 * [directories] ([MainSources]); none when they keep every rule.
 */
fun gradleModelViolations(
    modules: List<String>,
    dependencies: Map<String, Set<String>>,
    directories: Map<String, Set<String>>,
): List<String> = unread(modules, dependencies, "project dependencies") + unread(modules, directories, "source directories") +
    ModuleGraph(dependencies).violations + MainSources(directories).violations

/**
 * The lists in a file the `moduleEdges` task wrote, its [text]: a line for each module, `module=item,item`, the list
 * empty when the module has none.
 */
fun moduleLists(text: String): Map<String, Set<String>> = text.lines().filter { it.isNotBlank() }.associate { line ->
    line.substringBefore('=') to line.substringAfter('=').split(',').filter { it.isNotEmpty() }.toSet()
}

/**
 * A violation when what was read from Gradle's model, [read] by module, misses one of [modules] or holds a module that
 * is not one of them, so a module left out of what Gradle wrote fails rather than goes unchecked; none when it holds
 * exactly [modules]. [what] names what was read.
 */
fun unread(modules: List<String>, read: Map<String, Set<String>>, what: String): List<String> {
    val gaps = (modules - read.keys).map { "$it missing" } + (read.keys - modules.toSet()).map { "$it not a module" }
    return if (gaps.isEmpty()) emptyList() else listOf("Gradle's $what must be read for every module and no other: " + gaps.joinToString("; "))
}
