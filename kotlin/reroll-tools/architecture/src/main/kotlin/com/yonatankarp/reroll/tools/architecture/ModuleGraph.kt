package com.yonatankarp.reroll.tools.architecture

/**
 * Which modules each module's main code depends on, as its build file writes it, and which of those edges are refused.
 *
 * [buildFiles] are the texts of each module's `build.gradle.kts`, by module (`reroll-domain/kernel`). An edge is a
 * `project(":…")` handed to a configuration, outside comments. It is a test's, and not read, when the configuration's
 * name or a block it sits in names a test (`testImplementation(…)`, `commonTest.dependencies { … }`).
 *
 * [violations] lists each rule the edges break, all of them at once: an edge out of its module's layer to a layer
 * further out (see [INWARD]), a rule system's edge to any module but the [KERNEL], a driving adapter's edge to any
 * module but the application's ports, the [KERNEL] and third-party code, an edge to the [USE_CASES] or the [SAVE_JSON]
 * from any module but a composition root (a module under `reroll-app/`), and an edge to the [HARNESS] or a test rule
 * system (a module under `reroll-fixtures/`) from what ships, every module but those.
 */
class ModuleGraph(buildFiles: Map<String, String>) {
    val edges: Map<String, Set<String>> = buildFiles.mapValues { (_, text) -> mainDependencies(text) }.toSortedMap()

    /** Each rule the build files break, with the edges that break it; none when they keep every rule. */
    val violations: List<String> = listOf(
        "A module depends on a layer further out than its own: " to edges { from, to ->
            to.layer() !in INWARD[from.layer()].orEmpty()
        },
        "A rule system may depend only on the kernel: " to edges { from, to ->
            from.startsWith("reroll-plugins/") && to != KERNEL
        },
        "A driving adapter may depend only on the application's ports, the kernel and third-party code: " to
            edges { from, to -> from.startsWith(DRIVING_ADAPTERS) && to != PORTS && to != KERNEL && to.layer() != THIRD_PARTY },
        "Only a composition root (a module under reroll-app/) may depend on the application's use cases: " to
            edges { from, to -> to == USE_CASES && from.layer() != APPS },
        "Only a composition root (a module under reroll-app/) may depend on the JSON save format: " to
            edges { from, to -> to == SAVE_JSON && from.layer() != APPS },
        "Only the harness ($HARNESS) and a test rule system may depend on either: " to edges { from, to ->
            (to == HARNESS || to.layer() == FIXTURES) && from != HARNESS && from.layer() != FIXTURES
        },
    ).filter { (_, breaches) -> breaches.isNotEmpty() }.map { (rule, breaches) -> rule + breaches.joinToString("; ") }

    /** Each edge [refused] refuses, as `from -> to`. */
    private fun edges(refused: (from: String, to: String) -> Boolean): List<String> =
        edges.flatMap { (from, targets) -> targets.filter { refused(from, it) }.map { "$from -> $it" } }
}

private const val PORTS = "reroll-application/port"
private const val APPS = "reroll-app"
private const val FIXTURES = "reroll-fixtures"
private const val THIRD_PARTY = "third-party"

/**
 * The layers each layer's main code may depend on, from the domain at the centre outward. A layer not listed, such as
 * third-party code, depends on none. Which way modules point within a layer is the build's to keep: it refuses a cycle.
 */
private val INWARD = mapOf(
    "reroll-domain" to setOf("reroll-domain"),
    "reroll-application" to setOf("reroll-domain", "reroll-application"),
    "reroll-plugins" to setOf("reroll-domain"),
    "reroll-adapters" to setOf("reroll-domain", "reroll-application", "reroll-plugins", "reroll-adapters", THIRD_PARTY),
    FIXTURES to setOf("reroll-domain", "reroll-application", "reroll-adapters", FIXTURES),
    APPS to setOf(
        "reroll-domain", "reroll-application", "reroll-plugins", "reroll-adapters", FIXTURES, APPS, THIRD_PARTY,
    ),
)

/** A module's layer: the first folder of its path. */
private fun String.layer(): String = substringBefore('/')

private val dependency = Regex("""(\w+)\s*\(\s*project\s*\(\s*"([^"]*)"\s*\)""")

private val test = Regex("test", RegexOption.IGNORE_CASE)

// shortcut: a `//` right after a colon is taken for a URL's and kept, and a brace inside a text counts as a block's; a
// build file that trips either would need a real Kotlin reader.
private val comment = Regex("""/\*.*?\*/|(?<!:)//[^\n]*""", RegexOption.DOT_MATCHES_ALL)

/** The modules a build file's [text] hands to a configuration of main code, as paths (`reroll-domain/kernel`). */
private fun mainDependencies(text: String): Set<String> {
    val code = text.replace(comment, " ")
    return dependency.findAll(code)
        .filterNot { test.containsMatchIn(it.groupValues[1]) || blocksAround(code, it.range.first).any(test::containsMatchIn) }
        .map { it.groupValues[2].removePrefix(":").replace(':', '/') }
        .toSortedSet()
}

/** What opens each block [at] lies in, outermost first: the code before its `{` on the same line. */
private fun blocksAround(code: String, at: Int): List<String> {
    val open = ArrayDeque<String>()
    var start = 0
    for (index in 0 until at) {
        when (code[index]) {
            '{' -> open.addLast(code.substring(start, index).trim()).also { start = index + 1 }
            '}' -> open.removeLastOrNull().also { start = index + 1 }
            '\n', ';' -> start = index + 1
        }
    }
    return open.toList()
}
