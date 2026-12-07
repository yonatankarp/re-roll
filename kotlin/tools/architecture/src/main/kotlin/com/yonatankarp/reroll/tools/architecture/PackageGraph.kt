package com.yonatankarp.reroll.tools.architecture

/** The package every package of the game lives under. */
const val ROOT = "com.yonatankarp.reroll"

/** The application's use cases, which no adapter reads: an adapter reads the application's ports alone. */
private const val USE_CASES = "$ROOT.application.usecase"

/**
 * Which packages each module's main sources declare, and which packages and modules they refer to.
 *
 * [sources] are the texts of every main source file, by module. A file refers to a package of ours by naming it in
 * an import or in code; the longest declared package a name starts with is the one meant. Comment lines are not read.
 * Same-package references give no edge. A cycle between packages or between modules is refused, and so is a package
 * of an adapter (a module under `adapters/`) that refers to the application's use cases.
 */
class PackageGraph(sources: Map<String, List<String>>) {
    val packagesOf: Map<String, Set<String>>
    val packageEdges: Map<String, Set<String>>
    val moduleEdges: Map<String, Set<String>>

    init {
        val files = sources.mapValues { (_, texts) -> texts.map(::parse) }
        packagesOf = files.mapValues { (_, parsed) -> parsed.map { it.first }.toSortedSet() }
        val moduleOf = packagesOf.flatMap { (module, packages) -> packages.map { it to module } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (name, modules) ->
                modules.singleOrNull() ?: error("Package $name is declared in ${modules.sorted()}")
            }
        fun packageOf(name: String): String? =
            moduleOf.keys.filter { name == it || name.startsWith("$it.") }.maxByOrNull { it.length }
        packageEdges = files.values.flatten().groupBy({ it.first }, { it.second })
            .mapValues { (from, names) -> names.flatten().mapNotNull(::packageOf).filter { it != from }.toSortedSet() }
            .toSortedMap()
        moduleEdges = packageEdges.entries
            .groupBy({ moduleOf.getValue(it.key) }, { it.value.map(moduleOf::getValue) })
            .mapValues { (from, targets) -> targets.flatten().filter { it != from }.toSortedSet() }
            .toSortedMap()
        for ((kind, edges) in listOf("packages" to packageEdges, "modules" to moduleEdges)) {
            val cycles = cycles(edges)
            check(cycles.isEmpty()) {
                "A cycle between $kind: ${cycles.joinToString("; ") { it.joinToString(" <-> ") }}"
            }
        }
        val intoUseCases = packageEdges.filterKeys { moduleOf.getValue(it).startsWith("adapters/") }
            .flatMap { (from, to) -> to.filter { it == USE_CASES || it.startsWith("$USE_CASES.") }.map { "$from -> $it" } }
        check(intoUseCases.isEmpty()) {
            "An adapter reads the application's use cases, where it may read only its ports: ${intoUseCases.joinToString("; ")}"
        }
    }
}

private val reference = Regex("""\b${Regex.escape(ROOT)}(?:\.\w+)+""")

/** A file's package and the names of ours it mentions outside comments. */
private fun parse(text: String): Pair<String, List<String>> {
    val code = text.lines().map { it.trim().replace("`", "") }
        .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
    val name = code.first { it.startsWith("package ") }.removePrefix("package ").trim()
    return name to code
        .filterNot { it.startsWith("package ") }.flatMap { line -> reference.findAll(line).map { it.value } }
}

/** Groups of nodes that reach each other, each sorted. */
private fun cycles(edges: Map<String, Set<String>>): List<List<String>> {
    fun reach(from: String): Set<String> {
        val seen = mutableSetOf<String>()
        val next = ArrayDeque(edges[from].orEmpty())
        while (next.isNotEmpty()) next.removeFirst().let { if (seen.add(it)) next.addAll(edges[it].orEmpty()) }
        return seen
    }
    val reached = edges.keys.associateWith(::reach)
    val looped = reached.filter { (node, nodes) -> node in nodes }.keys
    return looped.map { node -> looped.filter { node in reached.getValue(it) && it in reached.getValue(node) } }
        .map { it.sorted() }.distinct()
}
