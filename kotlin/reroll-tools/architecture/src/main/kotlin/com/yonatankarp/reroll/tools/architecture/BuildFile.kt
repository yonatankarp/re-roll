package com.yonatankarp.reroll.tools.architecture

/**
 * The modules a module's `build.gradle.kts` [text] hands its main code, read for [ModuleGraph].
 *
 * A dependency is read in one form only, `configuration(project(":a:b"))`, outside comments and texts. It is a test's,
 * and left out, when the configuration or a block it sits in is named for a test: `test` or `Test` as a word or a part
 * of a camel-case name (`testImplementation(…)`, `commonTest.dependencies { … }`), never inside a longer word such as
 * `latest`. Any other `project(` or `projects.` is [unread] rather than passed over, so the check fails closed.
 */
class BuildFile(text: String) {
    /** The modules main code depends on, as paths (`reroll-domain/kernel`). */
    val mainDependencies: Set<String>

    /** The lines naming a project in a form this reader does not take. */
    val unread: List<String>

    init {
        val code = Blanked(text)
        val read = dependency.findAll(code.withTexts).filter { code.bare[it.projectAt] == 'p' }.toList()
        mainDependencies = read
            .filterNot { match ->
                namesATest(match.groupValues[1]) ||
                    blocksAround(code.bare, match.range.first).any { opener -> word.findAll(opener).any { namesATest(it.value) } }
            }
            .map { it.groupValues[2].removePrefix(":").replace(':', '/') }
            .toSortedSet()
        val readAt = read.map { it.projectAt }.toSet()
        unread = projectNamed.findAll(code.bare).map { it.range.first }.filter { it !in readAt }
            .map { at -> lineAround(text, at) }.distinct().toList()
    }
}

// A configuration (group 1) handed a project by a plain path (group 2), the one form read.
private val dependency = Regex("""(\w+)\s*\(\s*project\s*\(\s*"([^"$\\]*)"\s*\)\s*\)""")

/** Where the word `project` of a [dependency] starts in the text. */
private val MatchResult.projectAt: Int get() = range.first + value.indexOf("project", groupValues[1].length)

// Each mention of a project, read or not: a call of `project(` or Gradle's typesafe `projects.` accessors.
private val projectNamed = Regex("""\bproject\s*\(|\bprojects\s*\.""")

private val word = Regex("""\w+""")

// `test` or `Test` as a word or a camel-case part of one: testImplementation, jvmTest, androidUnitTest, never latest.
private val testPart = Regex("""^test(?![a-z])|(?<=[a-z0-9])Test(?![a-z])""")

private fun namesATest(name: String): Boolean = testPart.containsMatchIn(name)

/** The line of [text] that [at] lies on, trimmed. */
private fun lineAround(text: String, at: Int): String =
    text.substring(text.lastIndexOf('\n', at - 1) + 1, text.indexOf('\n', at).takeIf { it >= 0 } ?: text.length).trim()

/** What opens each block [at] lies in, outermost first: the code before its `{`, back to the line's start. */
private fun blocksAround(bare: String, at: Int): List<String> {
    val open = ArrayDeque<String>()
    var start = 0
    for (index in 0 until at) {
        when (bare[index]) {
            '{' -> open.addLast(bare.substring(start, index).trim()).also { start = index + 1 }
            '}' -> open.removeLastOrNull().also { start = index + 1 }
            '\n', ';' -> start = index + 1
        }
    }
    return open.toList()
}

/**
 * A build file's text with its comments blanked ([withTexts]) and also what its texts in quotes hold ([bare]), each
 * blanked character a space so both line up with the text. A text's `${…}` is blanked with it.
 *
 * shortcut: a text holding a quote inside its `${…}`, and a quote in a character literal, end the text early; a build
 * file that writes either near a dependency would need a real Kotlin reader.
 */
private class Blanked(private val text: String) {
    private val texts = StringBuilder(text)
    private val all = StringBuilder(text)
    private var at = 0

    val withTexts: String
    val bare: String

    init {
        while (at < text.length) {
            when {
                text.startsWith("//", at) -> blank(text.indexOf('\n', at).takeIf { it >= 0 } ?: text.length, comment = true)
                text.startsWith("/*", at) -> blank(text.indexOf("*/", at + 2).takeIf { it >= 0 }?.plus(2) ?: text.length, comment = true)
                text.startsWith(RAW, at) -> quoted(RAW)
                text[at] == '"' -> quoted("\"")
                else -> at++
            }
        }
        withTexts = texts.toString()
        bare = all.toString()
    }

    /** A text in [quote]s: its quotes kept, what it holds blanked in [bare]. */
    private fun quoted(quote: String) {
        at += quote.length
        var end = at
        while (end < text.length && !text.startsWith(quote, end) && (quote == RAW || text[end] != '\n')) {
            end += if (quote != RAW && text[end] == '\\') 2 else 1
        }
        blank(minOf(end, text.length), comment = false)
        at = minOf(end + quote.length, text.length)
    }

    /** Blanks from [at] up to [end] in [bare], and in [withTexts] too for a [comment]; line breaks stay. */
    private fun blank(end: Int, comment: Boolean) {
        for (index in at until end) {
            if (text[index] != '\n') {
                all[index] = ' '
                if (comment) texts[index] = ' '
            }
        }
        at = end
    }

    private companion object {
        const val RAW = "\"\"\""
    }
}
