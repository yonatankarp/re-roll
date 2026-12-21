package com.yonatankarp.reroll.tools.architecture

/**
 * Which modules each module's main code depends on, and which of those edges are refused.
 *
 * [edges] are each module's project dependencies of main code, by module (`reroll-domain/kernel`), as Gradle's own
 * model holds them: the architecture module's `moduleEdges` task writes them, and [moduleLists] reads what it wrote.
 *
 * [violations] lists each rule the edges break, all of them at once: an edge out of its module's layer to a layer
 * further out (see [INWARD]), a rule system's edge to any module but the [KERNEL], a driving adapter's edge to any
 * module but the application's ports, the [KERNEL] and third-party code, an edge to the [USE_CASES] or the [SAVE_JSON]
 * from any module but a composition root (a module under `reroll-app/`), and an edge to the [HARNESS] or a test rule
 * system (a module under `reroll-fixtures/`) from what ships, every module but those. A tool (a module under
 * `reroll-tools/`, such as the importer) may depend on the domain, the rule systems, the adapters, third-party code,
 * another tool and, of the composition roots, only [INSTALLED], whose check of the plugins it runs; no other layer
 * lists the tools, so nothing that ships depends on one.
 */
class ModuleGraph(val edges: Map<String, Set<String>>) {
    /** Each rule the edges break, with the edges that break it; none when they keep every rule. */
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
        "Of the composition roots, a tool may depend only on $INSTALLED: " to edges { from, to ->
            from.layer() == TOOLS && to.layer() == APPS && to != INSTALLED
        },
        "Only the harness ($HARNESS) and a test rule system may depend on either: " to edges { from, to ->
            (to == HARNESS || to.layer() == FIXTURES) && from != HARNESS && from.layer() != FIXTURES
        },
    ).filter { (_, breaches) -> breaches.isNotEmpty() }.map { (rule, breaches) -> rule + breaches.joinToString("; ") }

    /** Each edge [refused] refuses, as `from -> to`. */
    private fun edges(refused: (from: String, to: String) -> Boolean): List<String> =
        edges.flatMap { (from, targets) -> targets.filter { refused(from, it) }.map { "$from -> $it" } }.sorted()
}

private const val PORTS = "reroll-application/port"
private const val APPS = "reroll-app"
private const val FIXTURES = "reroll-fixtures"
private const val THIRD_PARTY = "third-party"
private const val TOOLS = "reroll-tools"
private const val INSTALLED = "reroll-app/installed"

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
    TOOLS to setOf("reroll-domain", "reroll-plugins", "reroll-adapters", THIRD_PARTY, TOOLS, APPS),
)

/** A module's layer: the first folder of its path. */
private fun String.layer(): String = substringBefore('/')
