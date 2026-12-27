package com.yonatankarp.reroll.tools.architecture

/**
 * The built modules as a Mermaid flowchart: a boundary per layer (a module path's first folder), a boundary per module
 * inside it titled by its domain, and the module's packages inside that with the edges between them. Modules are
 * joined by one edge per pair, not by their packages' edges.
 */
fun components(graph: PackageGraph, settings: Settings): String {
    val layers = graph.packagesOf.keys.groupBy { it.substringBefore('/') }.toSortedMap()
    val lines = layers.flatMap { (layer, modules) ->
        listOf("subgraph layer_${id(layer)}[\"${settings.layers[layer] ?: layer}\"]") +
            modules.flatMap { module(it, graph, settings).map { line -> "    $line" } } +
            "end"
    } + graph.moduleEdges.flatMap { (from, to) -> to.map { "module_${id(from)} --> module_${id(it)}" } }
    return (listOf("flowchart BT") + lines.map { "    $it" }).joinToString("\n")
}

private fun module(module: String, graph: PackageGraph, settings: Settings): List<String> {
    val packages = graph.packagesOf.getValue(module)
    val title = settings.domains[module]?.let { "$it — $module" } ?: module
    return listOf("subgraph module_${id(module)}[\"$title\"]") +
        packages.map { "    package_${id(it.short())}[\"${it.short().substringAfter('.')}\"]" } +
        packages.flatMap { from ->
            graph.packageEdges.getValue(from).filter { it in packages }
                .map { "    package_${id(from.short())} --> package_${id(it.short())}" }
        } +
        "end"
}

private fun id(name: String): String = name.replace(Regex("[^A-Za-z0-9]"), "_")
