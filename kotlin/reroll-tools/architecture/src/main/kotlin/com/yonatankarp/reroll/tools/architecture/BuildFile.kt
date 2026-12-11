package com.yonatankarp.reroll.tools.architecture

/**
 * The modules a module's `build.gradle.kts` [text] hands its main code, read for [ModuleGraph].
 *
 * A dependency is read in one form only, `configuration(project(":a:b"))`, as a statement of its own: outside
 * comments and texts, and outside any call's arguments, so a wrapper such as `testFixtures(…)` or `platform(…)` is never
 * taken for a configuration. It is a test's, and left out, when its configuration is named for a test, or a block it
 * sits in opens a source set named for one (`jvmTest {`, `commonTest.dependencies {`, `val jvmTest by getting {`):
 * `test` or `Test` as a word or a camel-case part of the name (`testImplementation`, `androidUnitTest`), never inside a
 * longer word such as `latest`, and never a word of a condition (`if (!isTest) {`). A block whose opener has any other
 * shape holds main code. Any other `project(` or `projects.` is [unread] rather than passed over, so the check fails
 * closed.
 */
class BuildFile(text: String) {
    /** The modules main code depends on, as paths (`reroll-domain/kernel`). */
    val mainDependencies: Set<String>

    /** The lines naming a project in a form this reader does not take. */
    val unread: List<String>

    init {
        // The path is read from the text itself; a match whose `project` is blanked lies in a comment or a text.
        val bare = Blanked(text).bare
        val read = dependency.findAll(text)
            .filter { bare[it.projectAt] == 'p' && openCalls(bare, it.range.first) == 0 }
            .toList()
        mainDependencies = read
            .filterNot { match ->
                namesATest(match.groupValues[1]) ||
                    blocksAround(bare, match.range.first).any { opener -> sourceSetOf(opener)?.let(::namesATest) == true }
            }
            .map { it.groupValues[2].removePrefix(":").replace(':', '/') }
            .toSortedSet()
        val readAt = read.map { it.projectAt }.toSet()
        unread = projectNamed.findAll(bare).map { it.range.first }.filter { it !in readAt }
            .map { at -> lineAround(text, at) }.distinct().toList()
    }
}

// A configuration (group 1) handed a project by a plain path (group 2), the one form read.
private val dependency = Regex("""(\w+)\s*\(\s*project\s*\(\s*"([^"$\\]*)"\s*\)\s*\)""")

/** Where the word `project` of a [dependency] starts in the text. */
private val MatchResult.projectAt: Int get() = range.first + value.indexOf("project", groupValues[1].length)

// Each mention of a project, read or not: a call of `project(` or Gradle's typesafe `projects.` accessors.
private val projectNamed = Regex("""\bproject\s*\(|\bprojects\s*\.""")

// The openers that name a source set: `jvmTest`, `jvmTest.dependencies`, `val jvmTest by getting`.
private val sourceSet = Regex("""^(?:val\s+)?(\w+)(?:\.dependencies|\s+by\s+\w+)?$""")

/** The source set a block's [opener] names, or null when it names none, as a condition or a call does. */
private fun sourceSetOf(opener: String): String? = sourceSet.matchEntire(opener)?.groupValues?.get(1)

// `test` or `Test` as a word or a camel-case part of one: testImplementation, jvmTest, androidUnitTest, never latest.
private val testPart = Regex("""^test(?![a-z])|(?<=[a-z0-9])Test(?![a-z])""")

private fun namesATest(name: String): Boolean = testPart.containsMatchIn(name)

/** How many calls' parentheses are open at [at] in the [bare] text. */
private fun openCalls(bare: String, at: Int): Int = bare.take(at).count { it == '(' } - bare.take(at).count { it == ')' }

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
