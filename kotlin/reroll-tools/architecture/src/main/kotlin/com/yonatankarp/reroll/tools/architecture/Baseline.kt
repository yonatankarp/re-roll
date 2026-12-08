package com.yonatankarp.reroll.tools.architecture

/**
 * The graph as text: the modules read, each module edge, each package's edges, then the packages that refer to no
 * other. Packages are named without [ROOT]; a line longer than [WIDTH] wraps under its first target.
 */
fun baseline(graph: PackageGraph): String {
    val modules = listOf("modules: ${graph.packagesOf.keys.sorted().joinToString()}") +
        graph.moduleEdges.flatMap { (from, to) -> to.map { "module: $from -> $it" } }
    val packages = graph.packageEdges.filterValues { it.isNotEmpty() }
        .map { (from, to) -> wrapped("${from.short()} -> ", to.map { it.short() }) }
    val leaves = graph.packageEdges.filterValues { it.isEmpty() }.keys.map { it.short() }
    val none = if (leaves.isEmpty()) emptyList() else listOf(wrapped("", leaves) + " -> (none)")
    return (modules + packages + none).joinToString("\n")
}

/** `kernel.check` for `com.yonatankarp.reroll.kernel.check`. */
fun String.short(): String = removePrefix("$ROOT.")

private const val WIDTH = 120

private fun wrapped(head: String, names: List<String>): String {
    val lines = mutableListOf(head + names.first())
    for (name in names.drop(1)) {
        if (lines.last().length + ", $name".length <= WIDTH) {
            lines[lines.lastIndex] += ", $name"
        } else {
            lines[lines.lastIndex] += ","
            lines += " ".repeat(head.length) + name
        }
    }
    return lines.joinToString("\n")
}
