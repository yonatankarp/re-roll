package com.yonatankarp.reroll.tools.architecture

/** The package every package of the game lives under. */
const val ROOT = "com.yonatankarp.reroll"

/** The application's use cases, which no adapter reads: an adapter reads the application's ports alone. */
private const val USE_CASES = "$ROOT.application.usecase"

/**
 * Which packages each module's main sources declare, and which packages and modules they refer to.
 *
 * [sources] are the texts of every main source file, by module. A file refers to a package of ours by naming it in
 * an import or in code, on one line or split across several; the longest declared package a name starts with is the
 * one meant. Comments are not read.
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

private val declaration = Regex("""^\s*package\s+([\w.]+)""", RegexOption.MULTILINE)

// A dot with spaces or line breaks around it, as a name split across lines is written.
private val splitDot = Regex("""\s*\.\s*(?=\w)""")

/** A file's package and the names of ours it mentions outside comments, each whole however its lines split it. */
private fun parse(text: String): Pair<String, List<String>> {
    val code = withoutComments(text).replace("`", "")
    val name = requireNotNull(declaration.find(code)) { "A source file declares no package" }.groupValues[1]
    return name to reference.findAll(code.replaceFirst(declaration, "").replace(splitDot, ".")).map { it.value }.toList()
}

/**
 * [text] without its comments: from `//` to the end of the line, and from `/*` to the `*/` that closes it, these
 * nesting. What is inside text or a character in quotes is kept as written, so a `//` there starts no comment.
 */
private fun withoutComments(text: String): String {
    val code = StringBuilder()
    var at = 0
    var depth = 0
    var quote: String? = null
    while (at < text.length) {
        val open = quote
        val step = when {
            depth > 0 -> when {
                text.startsWith("/*", at) -> 2.also { depth++ }
                text.startsWith("*/", at) -> 2.also { depth-- }
                else -> 1
            }.also { if (depth == 0) code.append(' ') }
            open != null -> when {
                open != "\"\"\"" && text[at] == '\\' -> 2
                text.startsWith(open, at) -> open.length.also { quote = null }
                else -> 1
            }.also { code.append(text, at, minOf(at + it, text.length)) }
            text.startsWith("//", at) -> (text.indexOf('\n', at).takeIf { it >= 0 } ?: text.length) - at
            text.startsWith("/*", at) -> 2.also { depth = 1 }
            else -> listOf("\"\"\"", "\"", "'").firstOrNull { text.startsWith(it, at) }.let { opening ->
                quote = opening
                (opening?.length ?: 1).also { code.append(text, at, at + it) }
            }
        }
        at += step
    }
    return code.toString()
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
