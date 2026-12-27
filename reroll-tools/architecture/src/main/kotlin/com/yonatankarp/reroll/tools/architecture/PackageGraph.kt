package com.yonatankarp.reroll.tools.architecture

/** The package every package of the game lives under. */
const val ROOT = "com.yonatankarp.reroll"

/**
 * Which packages each module's main sources declare, and which packages and modules they refer to.
 *
 * [sources] are the texts of every main source file, by module. A file refers to a package of ours by naming it in
 * an import or in code, on one line or split across several; the longest declared package a name starts with is the
 * one meant. Comments are not read, nor what a text or a character in quotes holds, but for the code in a template.
 * Same-package references give no edge.
 *
 * [violations] lists each of the [packageRules] the sources break, all of them at once, in that order.
 *
 * [desktop] are the texts of each module's desktop-only main source files (`src/jvmMain`), read as [sources] are but
 * for that one check. Test sources are not read.
 */
class PackageGraph(
    internal val sources: Map<String, List<String>>,
    desktop: Map<String, List<String>> = emptyMap(),
) {
    val packagesOf: Map<String, Set<String>>
    val packageEdges: Map<String, Set<String>>
    val moduleEdges: Map<String, Set<String>>

    /** The code of each module's main source files, its [sources] and its desktop ones, by module. */
    internal val codes: Map<String, List<String>>

    /** Each module's main source files, its [sources] and its desktop ones, without their comments, texts kept. */
    internal val uncommented: Map<String, List<String>>

    private val modules: Map<String, String>

    /** Each rule the sources break, with the names that break it; none when they keep every rule. */
    val violations: List<String>

    init {
        val every = (sources.keys + desktop.keys).associateWith { sources[it].orEmpty() + desktop[it].orEmpty() }
        codes = every.mapValues { (_, texts) -> texts.map(::code) }
        uncommented = every.mapValues { (_, texts) -> texts.map(::uncommented) }
        val files = codes.mapValues { (_, read) -> read.map(::parse) }
        packagesOf = files.mapValues { (_, parsed) -> parsed.map { it.first }.toSortedSet() }
        modules = packagesOf.flatMap { (module, packages) -> packages.map { it to module } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (name, modules) ->
                modules.singleOrNull() ?: error("Package $name is declared in ${modules.sorted()}")
            }
        fun packageOf(name: String): String? =
            modules.keys.filter { name == it || name.startsWith("$it.") }.maxByOrNull { it.length }
        packageEdges = files.values.flatten().groupBy({ it.first }, { it.second })
            .mapValues { (from, names) -> names.flatten().mapNotNull(::packageOf).filter { it != from }.toSortedSet() }
            .toSortedMap()
        moduleEdges = packageEdges.entries
            .groupBy({ modules.getValue(it.key) }, { it.value.map(modules::getValue) })
            .mapValues { (from, targets) -> targets.flatten().filter { it != from }.toSortedSet() }
            .toSortedMap()
        violations = packageRules.mapNotNull { rule ->
            rule.breaches(this).takeIf { it.isNotEmpty() }?.let { rule.message + it.joinToString("; ") }
        }
    }

    /** The module that declares the package [name]. */
    internal fun moduleOf(name: String): String = modules.getValue(name)

    /** Each package edge [refused] refuses, as `from -> to`, in the order of [packageEdges]. */
    internal fun edges(refused: (from: String, to: String) -> Boolean): List<String> =
        packageEdges.flatMap { (from, targets) -> targets.filter { refused(from, it) }.map { "$from -> $it" } }
}

private val reference = Regex("""\b${Regex.escape(ROOT)}(?:\.\w+)+""")

private val declaration = Regex("""^\s*package\s+([\w.]+)""", RegexOption.MULTILINE)

// A dot with spaces or line breaks around it, as a name split across lines is written.
private val splitDot = Regex("""\s*\.\s*(?=\w)""")

/** The code of a source [text], with each name whole however its lines split it. */
internal fun code(text: String): String = Code(text).read().replace(splitDot, ".")

/** A source or build script [text] without its comments, its texts kept as written, quotes and all. */
internal fun uncommented(text: String): String = Code(text, keepsTexts = true).read()

/** A file's package and the names of ours its [code] mentions. */
internal fun parse(code: String): Pair<String, List<String>> {
    val name = requireNotNull(declaration.find(code)) { "A source file declares no package" }.groupValues[1]
    return name to reference.findAll(code.replaceFirst(declaration, "")).map { it.value }.toList()
}

/**
 * The code of a source [text]: without its comments, from `//` to the end of the line and from `/*` to the `*/` that
 * closes it, these nesting, and without what a text or a character in quotes holds, but with the code a text holds
 * in `${…}`, read as code again. A comment or a template leaves a space, so the words on either side stay apart. A
 * name in backticks is kept without them, whatever it holds: a quote there opens no text, a slash no comment. One that
 * [keepsTexts] keeps each text as written, quotes and all, single ones too, and only leaves the comments out.
 */
private class Code(private val text: String, private val keepsTexts: Boolean = false) {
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
        if (keepsTexts) return keptAsWritten(quote)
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

    /** A text in [quote]s kept as written, its escapes and templates with it. */
    private fun keptAsWritten(quote: String) {
        val start = at
        at += quote.length
        while (at < text.length && !text.startsWith(quote, at)) at += if (quote != RAW && text[at] == '\\') 2 else 1
        at = minOf(at + quote.length, text.length)
        kept.append(text, start, at)
    }

    /** A character in single quotes, or, kept as written where [keepsTexts], a Groovy script's text in them. */
    private fun character() {
        val start = at
        at++
        while (at < text.length && text[at] != '\'') at += if (text[at] == '\\') 2 else 1
        at = minOf(at + 1, text.length)
        if (keepsTexts) kept.append(text, start, at)
    }

    private companion object {
        const val RAW = "\"\"\""
    }
}
