package com.yonatankarp.reroll.tools.architecture

import java.io.File

/**
 * Each architecture rule [modules] under [root] break, in their main code ([PackageGraph]), in their build files
 * ([buildFileOptIns]) and in their main code as Gradle's model holds it, which the `moduleEdges` task writes: the
 * project dependencies to [edges] ([ModuleGraph]) and the source directories to [sources] ([MainSources]); none when
 * they keep every rule.
 */
fun violations(root: File, modules: List<String>, edges: File, sources: File): List<String> =
    packageGraph(root, modules).violations +
        buildFileOptIns(modules.associateWith { root.resolve(it).resolve("build.gradle.kts").takeIf(File::isFile)?.readText().orEmpty() }) +
        gradleModelViolations(modules, moduleLists(edges.readText()), moduleLists(sources.readText()))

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
