package com.yonatankarp.reroll.tools.architecture

/**
 * The module of the application's use cases, which no adapter depends on: an adapter reads the application's ports
 * alone. [ModuleGraph] keeps the adapters' build files off it; this check says so again of the code as written.
 */
internal const val USE_CASES = "reroll-application/usecase"

/** The kernel, the one module a rule system (a module under `reroll-plugins/`) may name beside its own. */
internal const val KERNEL = "reroll-domain/kernel"

/**
 * The JSON save format, which only a composition root (a module under `reroll-app/`) wires: an adapter or a rule system
 * stores through the save adapter's records, never through one encoding of them.
 */
internal const val SAVE_JSON = "reroll-adapters/output/save-json"

/**
 * The harness, the one composition root that wires a test rule system: what ships (every other module under
 * `reroll-app/`) names neither it nor a test rule system (a module under `reroll-fixtures/`).
 */
internal const val HARNESS = "reroll-app/headless"

/**
 * The modules whose main code may name a serialization library, kotlinx-serialization or snakeyaml: the YAML content
 * adapter, the JSON save format, the bot's command line, which writes its report as JSON, the black box, whose
 * commands and screens are JSON lines as `play --script` speaks them, the releases on GitHub,
 * whose latest.json lists a release's installers, the stores on GitHub, whose store.json lists what a store offers, the Compose UI, whose navigation library knows each screen by a
 * @Serializable route, and the importer, a tool that reads the drafts it wrote back as YAML and a model's replies as
 * JSON. Everything else, a rule system's save code above all,
 * stores and reads through the save adapter's records in no encoding.
 */
private val ENCODINGS = setOf(
    "reroll-adapters/output/content-yaml",
    "reroll-adapters/output/save-json",
    "reroll-adapters/input/bot",
    "reroll-adapters/input/blackbox",
    "reroll-adapters/output/github-releases",
    "reroll-adapters/output/github-store",
    UI,
    "reroll-tools/importer",
)

/** The Compose UI, a driving adapter whose code is all shared, for the desktop now and the phones later. */
private const val UI = "reroll-adapters/input/ui-compose"

/** The one package of the UI that may name kotlinx-serialization: the frame's, where the screens' routes are. */
private const val ROUTES = "$ROOT.ui.frame"

/**
 * The application's driving ports. A driving adapter may name these, the packages they name, and its own packages:
 * nothing else of the game, so neither a run's state nor a rule system.
 */
private const val DRIVING_PORTS = "$ROOT.application.port.input"

/** The application's driven ports, which name the driving ports' types and are never named by them. */
private const val DRIVEN_PORTS = "$ROOT.application.port.output"

/** The driving adapters: the bot, the black box and the UI, each held to the [DRIVING_PORTS]. */
internal const val DRIVING_ADAPTERS = "reroll-adapters/input/"

/** The random bot, the one driving adapter that may also name the kernel's [DICE], to draw its own answers. */
private const val BOT = "reroll-adapters/input/bot"

/** The kernel's dice. */
private const val DICE = "$ROOT.kernel.dice"

/** A rule of the [PackageGraph]: the [message] that names it, and the [breaches] of it a graph holds, none if kept. */
internal class PackageRule(val message: String, val breaches: (PackageGraph) -> List<String>)

/**
 * The rules a [PackageGraph] holds its sources to, in the order its violations list them. A cycle between packages or
 * between modules is refused, and so is a package of an adapter (a module under `reroll-adapters/`) that refers to a
 * package of the application's use cases' module, a package of a rule system (a module under `reroll-plugins/`) that
 * refers to a package of any module but its own and the [KERNEL], a package of any module but [SAVE_JSON] itself and a
 * composition root (a module under `reroll-app/`) that refers to a package of [SAVE_JSON], a package of a composition
 * root but the [HARNESS] that refers to a package of the [HARNESS] or of a test rule system (a module under
 * `reroll-fixtures/`), a package of a module outside [ENCODINGS] that names a serialization library, a package of a
 * driving adapter (a module under [DRIVING_ADAPTERS]) that refers to a package of ours other than its own, the
 * [DRIVING_PORTS] and the packages they refer to, and for the [BOT] the kernel's [DICE], a package of the
 * [DRIVING_PORTS] that refers to one of the [DRIVEN_PORTS], a package of the domain, the application or a rule system
 * that names Java's I/O (`java.io`, `java.nio`, `java.net`, `javax.net`), main code outside [playsTheRun] that names
 * [PLAYS_THE_RUN], so opts into playing a session's run on, and any main code that suppresses an opt-in error, main code that casts (`as`, but not the safe
 * `as?`) or forces a value non-null (`!!`), and a package of the [UI]:
 * - that names kotlinx-serialization outside [ROUTES];
 * - whose shared or Android code names Java the shared code may not use, there being none of it on a phone: the
 *   desktop's windows and drawing (`java.awt`, `javax.swing`, `java.applet`, `javax.imageio`, `javax.print`, the
 *   `java.desktop` module), its sound (`javax.sound`), and the desktop's files and preferences (`java.io.File`,
 *   `java.util.prefs`), which Android has but iOS has not. Its desktop code, the `actual` side of what each platform
 *   answers for itself (the speakers, the decoder), may.
 */
internal val packageRules = listOf(
    PackageRule("A cycle between packages: ") { graph -> cycles(graph.packageEdges).map { it.joinToString(" <-> ") } },
    PackageRule("A cycle between modules: ") { graph -> cycles(graph.moduleEdges).map { it.joinToString(" <-> ") } },
    PackageRule("An adapter reads the application's use cases, where it may read only its ports: ") { graph ->
        graph.edges { from, to ->
            graph.moduleOf(from).startsWith("reroll-adapters/") && graph.moduleOf(to) == USE_CASES
        }
    },
    PackageRule("A rule system may name only its own packages and the kernel's: ") { graph ->
        graph.edges { from, to ->
            graph.moduleOf(from).startsWith("reroll-plugins/") &&
                graph.moduleOf(to) != graph.moduleOf(from) && graph.moduleOf(to) != KERNEL
        }
    },
    PackageRule("Only a composition root (a module under reroll-app/) may name the JSON save format: ") { graph ->
        graph.edges { from, to ->
            graph.moduleOf(from) != SAVE_JSON && !graph.moduleOf(from).startsWith("reroll-app/") &&
                graph.moduleOf(to) == SAVE_JSON
        }
    },
    PackageRule("Only the harness ($HARNESS) may name itself or a test rule system: ") { graph ->
        graph.edges { from, to ->
            graph.moduleOf(from).startsWith("reroll-app/") && graph.moduleOf(from) != HARNESS &&
                (graph.moduleOf(to) == HARNESS || graph.moduleOf(to).startsWith("reroll-fixtures/"))
        }
    },
    PackageRule("Only ${ENCODINGS.sorted()} may name a serialization library: ") { graph ->
        named(graph.codes.filterKeys { it !in ENCODINGS }.values.flatten(), serialization)
    },
    PackageRule("The UI may name a serialization library only in $ROUTES, where its routes are: ") { graph ->
        named(graph.codes[UI].orEmpty(), serialization).filterNot { it.startsWith("$ROUTES ->") }
    },
    PackageRule(
        "A driving adapter may name only its own packages, the application's driving ports and what they name, " +
            "and the bot the kernel's dice: ",
    ) { graph ->
        val drivingPorts = graph.packageEdges.filterKeys { it.within(DRIVING_PORTS) }
        val readable = drivingPorts.keys + drivingPorts.values.flatten()
        graph.edges { from, to ->
            val module = graph.moduleOf(from)
            module.startsWith(DRIVING_ADAPTERS) && to !in graph.packagesOf.getValue(module) && to !in readable &&
                !(module == BOT && to == DICE)
        }
    },
    PackageRule("The driving ports may not name the driven ports, which name theirs: ") { graph ->
        graph.edges { from, to -> from.within(DRIVING_PORTS) && to.within(DRIVEN_PORTS) }
    },
    PackageRule("The UI's shared code may not name the desktop's Java: ") { graph ->
        named(graph.sources[UI].orEmpty().map(::code), desktopJava)
    },
    PackageRule("The domain, the application and a rule system name no Java I/O: ") { graph ->
        named(graph.codes.filterKeys { module -> NO_IO.any(module::startsWith) }.values.flatten(), javaIo)
    },
    PackageRule("Only the use cases opt into playing a session's run on ($PLAYS_THE_RUN), and no main code turns off an opt-in error: ") { graph ->
        playsTheRunNamed(graph)
    },
    PackageRule("Main code may not cast or force a value non-null (as, !!): ") { graph ->
        named(graph.codes.values.flatten().map { it.replace(imports, "") }, cast)
    },
)

/** Whether this package is [name] or a package within it. */
private fun String.within(name: String): Boolean = this == name || startsWith("$name.")

// A hard cast and a non-null assertion. An import's alias is no cast, so imports are taken out first. A safe cast
// (`as?`) is not refused: rule 3 allows it to pick out a single variant of a sealed type.
private val cast = Regex("""!!|\bas\b(?!\?)""")

/** The layers whose main code does no I/O: the domain, the application and the rule systems. */
private val NO_IO = listOf("reroll-domain/", "reroll-application/", "reroll-plugins/")

// Java's files, streams and network, which a single JVM target lets shared code name.
private val javaIo = Regex("""\bjava\.(?:io|nio|net)\b|\bjavax\.net\b""")

private val imports = Regex("""^\s*import\s.*$""", RegexOption.MULTILINE)

// A name of kotlinx-serialization's, or of a package with a snakeyaml segment, such as snakeyaml-engine-kmp's.
private val serialization = Regex("""\bkotlinx\.serialization\b|\b(?:\w+\.)*snakeyaml\b""")

// The desktop's own Java: its windows, drawing, sound and printing, and the files and preferences iOS lacks.
private val desktopJava = Regex(
    """\b(?:java\.awt|java\.applet|java\.desktop|javax\.swing|javax\.sound|javax\.imageio|javax\.print|java\.util\.prefs)\b""" +
        """|\bjava\.io\.File\b""",
)

/** Each name [pattern] finds in the [codes] of a module, after the package of the file it is found in, sorted. */
private fun named(codes: List<String>, pattern: Regex): List<String> = codes.flatMap { code ->
    pattern.findAll(code).map { "${parse(code).first} -> ${it.value}" }
}.distinct().sorted()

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
