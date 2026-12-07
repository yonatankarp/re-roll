package com.yonatankarp.reroll.tools.architecture

/** The package every package of the game lives under. */
const val ROOT = "com.yonatankarp.reroll"

/**
 * The module of the application's use cases, which no adapter depends on: an adapter reads the application's ports
 * alone. The build files keep the adapters off it; this check says so again of the code as written.
 */
private const val USE_CASES = "application/usecase"

/**
 * Which packages each module's main sources declare, and which packages and modules they refer to.
 *
 * [sources] are the texts of every main source file, by module. A file refers to a package of ours by naming it in
 * an import or in code, on one line or split across several; the longest declared package a name starts with is the
 * one meant. Comments are not read, nor what a text or a character in quotes holds, but for the code in a template.
 * Same-package references give no edge. A cycle between packages or between modules is refused, and so is a package
 * of an adapter (a module under `adapters/`) that refers to a package of the application's use cases' module.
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
            .flatMap { (from, to) -> to.filter { moduleOf.getValue(it) == USE_CASES }.map { "$from -> $it" } }
        check(intoUseCases.isEmpty()) {
            "An adapter reads the application's use cases, where it may read only its ports: ${intoUseCases.joinToString("; ")}"
        }
    }
}

private val reference = Regex("""\b${Regex.escape(ROOT)}(?:\.\w+)+""")

private val declaration = Regex("""^\s*package\s+([\w.]+)""", RegexOption.MULTILINE)

// A dot with spaces or line breaks around it, as a name split across lines is written.
private val splitDot = Regex("""\s*\.\s*(?=\w)""")

/** A file's package and the names of ours its code mentions, each whole however its lines split it. */
private fun parse(text: String): Pair<String, List<String>> {
    val code = Code(text).read()
    val name = requireNotNull(declaration.find(code)) { "A source file declares no package" }.groupValues[1]
    return name to reference.findAll(code.replaceFirst(declaration, "").replace(splitDot, ".")).map { it.value }.toList()
}

/**
 * The code of a source [text]: without its comments, from `//` to the end of the line and from `/*` to the `*/` that
 * closes it, these nesting, and without what a text or a character in quotes holds, but with the code a text holds
 * in `${…}`, read as code again. A comment or a template leaves a space, so the words on either side stay apart. A
 * name in backticks is kept without them, whatever it holds: a quote there opens no text, a slash no comment.
 */
private class Code(private val text: String) {
    private val kept = StringBuilder()
    private var at = 0

    fun read(): String {
        code(inTemplate = false)
        return kept.toString()
    }

    /** Code up to the end, or, in a template, up to the `}` that closes it. */
    private fun code(inTemplate: Boolean) {
        var braces = 0
        while (at < text.length) {
            when {
                text.startsWith("//", at) -> at = text.indexOf('\n', at).takeIf { it >= 0 } ?: text.length
                text.startsWith("/*", at) -> comment()
                text.startsWith(RAW, at) -> quoted(RAW)
                text[at] == '"' -> quoted("\"")
                text[at] == '\'' -> character()
                text[at] == '`' -> backticked()
                inTemplate && text[at] == '}' && braces == 0 -> {
                    at++
                    return
                }
                else -> {
                    if (text[at] == '{') braces++
                    if (text[at] == '}') braces--
                    kept.append(text[at++])
                }
            }
        }
    }

    /** A name in backticks, kept without them; it ends at the next backtick or, unclosed, at the end of its line. */
    private fun backticked() {
        val end = text.indexOfAny(charArrayOf('`', '\n'), at + 1).takeIf { it >= 0 } ?: text.length
        kept.append(text, at + 1, end)
        at = if (end < text.length && text[end] == '`') end + 1 else end
    }

    private fun comment() {
        var depth = 0
        do {
            when {
                text.startsWith("/*", at) -> depth++.also { at += 2 }
                text.startsWith("*/", at) -> depth--.also { at += 2 }
                else -> at++
            }
        } while (depth > 0 && at < text.length)
        kept.append(' ')
    }

    /** A text in [quote]s; a raw one, in three, has no escapes and closes on the last three of a run of quotes. */
    private fun quoted(quote: String) {
        at += quote.length
        while (at < text.length) {
            when {
                quote != RAW && text[at] == '\\' -> at += 2
                text.startsWith("${'$'}{", at) -> {
                    at += 2
                    code(inTemplate = true)
                    kept.append(' ')
                }
                text.startsWith(quote, at) && !(quote == RAW && text.startsWith("$RAW\"", at)) -> {
                    at += quote.length
                    return
                }
                else -> at++
            }
        }
    }

    private fun character() {
        at++
        while (at < text.length && text[at] != '\'') at += if (text[at] == '\\') 2 else 1
        at++
    }

    private companion object {
        const val RAW = "\"\"\""
    }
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
