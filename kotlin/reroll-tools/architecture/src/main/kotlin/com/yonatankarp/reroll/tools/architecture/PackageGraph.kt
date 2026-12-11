package com.yonatankarp.reroll.tools.architecture

/** The package every package of the game lives under. */
const val ROOT = "com.yonatankarp.reroll"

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
 * adapter, the JSON save format, the bot's command line, which writes its report as JSON, the releases on GitHub,
 * whose latest.json lists a release's installers, and the Compose UI, whose navigation library knows each screen by a
 * @Serializable route. Everything else, a rule system's save code above all,
 * stores and reads through the save adapter's records in no encoding.
 */
private val ENCODINGS = setOf(
    "reroll-adapters/output/content-yaml",
    "reroll-adapters/output/save-json",
    "reroll-adapters/input/bot",
    "reroll-adapters/output/github-releases",
    UI,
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

/**
 * Which packages each module's main sources declare, and which packages and modules they refer to.
 *
 * [sources] are the texts of every main source file, by module. A file refers to a package of ours by naming it in
 * an import or in code, on one line or split across several; the longest declared package a name starts with is the
 * one meant. Comments are not read, nor what a text or a character in quotes holds, but for the code in a template.
 * Same-package references give no edge.
 *
 * [violations] lists each rule the sources break, all of them at once. A cycle between packages or between modules is
 * refused, and so is a package of an adapter (a module under `reroll-adapters/`) that refers to a package of the
 * application's use cases' module, a package of a rule system (a module under `reroll-plugins/`) that refers to a
 * package of any module but its own and the [KERNEL], a package of any module but [SAVE_JSON] itself and a composition
 * root (a module under `reroll-app/`) that refers to a package of [SAVE_JSON], a package of a composition root but the
 * [HARNESS] that refers to a package of the [HARNESS] or of a test rule system (a module under `reroll-fixtures/`), a
 * package of a module outside [ENCODINGS] that names a serialization library, a package of a driving adapter (a module
 * under [DRIVING_ADAPTERS]) that refers to a package of ours other than its own, the [DRIVING_PORTS] and the packages
 * they refer to, and for the [BOT] the kernel's [DICE], a package of the [DRIVING_PORTS] that refers to one of the
 * [DRIVEN_PORTS], a package of the domain, the application or a rule system that names Java's I/O (`java.io`,
 * `java.nio`, `java.net`, `javax.net`), main code that casts (`as`, but not the safe `as?`) or forces a value
 * non-null (`!!`), and a package of the [UI]:
 * - that names kotlinx-serialization outside [ROUTES];
 * - whose shared or Android code names Java the shared code may not use, there being none of it on a phone: the
 *   desktop's windows and drawing (`java.awt`, `javax.swing`, `java.applet`, `javax.imageio`, `javax.print`, the
 *   `java.desktop` module), its sound (`javax.sound`), and the desktop's files and preferences (`java.io.File`,
 *   `java.util.prefs`), which Android has but iOS has not. Its [desktop] code, the `actual` side of what each platform
 *   answers for itself (the speakers, the decoder), may.
 *
 * [desktop] are the texts of each module's desktop-only main source files (`src/jvmMain`), read as [sources] are but
 * for that one check. Test sources are not read.
 */
class PackageGraph(sources: Map<String, List<String>>, desktop: Map<String, List<String>> = emptyMap()) {
    val packagesOf: Map<String, Set<String>>
    val packageEdges: Map<String, Set<String>>
    val moduleEdges: Map<String, Set<String>>

    /** Each rule the sources break, with the names that break it; none when they keep every rule. */
    val violations: List<String>

    init {
        val every = (sources.keys + desktop.keys).associateWith { sources[it].orEmpty() + desktop[it].orEmpty() }
        val codes = every.mapValues { (_, texts) -> texts.map(::code) }
        val files = codes.mapValues { (_, read) -> read.map(::parse) }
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
        val found = mutableListOf<String>()
        fun refuse(rule: String, breaches: List<String>) {
            if (breaches.isNotEmpty()) found += rule + breaches.joinToString("; ")
        }
        for ((kind, edges) in listOf("packages" to packageEdges, "modules" to moduleEdges)) {
            refuse("A cycle between $kind: ", cycles(edges).map { it.joinToString(" <-> ") })
        }
        val intoUseCases = packageEdges.filterKeys { moduleOf.getValue(it).startsWith("reroll-adapters/") }
            .flatMap { (from, to) -> to.filter { moduleOf.getValue(it) == USE_CASES }.map { "$from -> $it" } }
        refuse("An adapter reads the application's use cases, where it may read only its ports: ", intoUseCases)
        val beyondKernel = packageEdges.filterKeys { moduleOf.getValue(it).startsWith("reroll-plugins/") }
            .flatMap { (from, to) ->
                to.filter { moduleOf.getValue(it) != moduleOf.getValue(from) && moduleOf.getValue(it) != KERNEL }
                    .map { "$from -> $it" }
            }
        refuse("A rule system may name only its own packages and the kernel's: ", beyondKernel)
        val intoJson = packageEdges
            .filterKeys { moduleOf.getValue(it) != SAVE_JSON && !moduleOf.getValue(it).startsWith("reroll-app/") }
            .flatMap { (from, to) -> to.filter { moduleOf.getValue(it) == SAVE_JSON }.map { "$from -> $it" } }
        refuse("Only a composition root (a module under reroll-app/) may name the JSON save format: ", intoJson)
        val intoTests = packageEdges
            .filterKeys { moduleOf.getValue(it).startsWith("reroll-app/") && moduleOf.getValue(it) != HARNESS }
            .flatMap { (from, to) ->
                to.filter { moduleOf.getValue(it) == HARNESS || moduleOf.getValue(it).startsWith("reroll-fixtures/") }
                    .map { "$from -> $it" }
            }
        refuse("Only the harness ($HARNESS) may name itself or a test rule system: ", intoTests)
        refuse(
            "Only ${ENCODINGS.sorted()} may name a serialization library: ",
            named(codes.filterKeys { it !in ENCODINGS }.values.flatten(), serialization),
        )
        refuse(
            "The UI may name a serialization library only in $ROUTES, where its routes are: ",
            named(codes[UI].orEmpty(), serialization).filterNot { it.startsWith("$ROUTES ->") },
        )
        val drivingPorts = packageEdges.filterKeys { it.within(DRIVING_PORTS) }
        val readable = drivingPorts.keys + drivingPorts.values.flatten()
        val beyondPorts = packageEdges.filterKeys { moduleOf.getValue(it).startsWith(DRIVING_ADAPTERS) }
            .flatMap { (from, to) ->
                val module = moduleOf.getValue(from)
                val dice = if (module == BOT) setOf(DICE) else emptySet()
                (to - packagesOf.getValue(module) - readable - dice).map { "$from -> $it" }
            }
        refuse(
            "A driving adapter may name only its own packages, the application's driving ports and what they name, " +
                "and the bot the kernel's dice: ",
            beyondPorts,
        )
        val intoDrivenPorts = drivingPorts
            .flatMap { (from, to) -> to.filter { it.within(DRIVEN_PORTS) }.map { "$from -> $it" } }
        refuse("The driving ports may not name the driven ports, which name theirs: ", intoDrivenPorts)
        refuse("The UI's shared code may not name the desktop's Java: ", named(sources[UI].orEmpty().map(::code), desktopJava))
        refuse(
            "The domain, the application and a rule system name no Java I/O: ",
            named(codes.filterKeys { module -> NO_IO.any(module::startsWith) }.values.flatten(), javaIo),
        )
        refuse(
            "Main code may not cast or force a value non-null (as, !!): ",
            named(codes.values.flatten().map { it.replace(imports, "") }, cast),
        )
        violations = found
    }
}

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

private val reference = Regex("""\b${Regex.escape(ROOT)}(?:\.\w+)+""")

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

private val declaration = Regex("""^\s*package\s+([\w.]+)""", RegexOption.MULTILINE)

// A dot with spaces or line breaks around it, as a name split across lines is written.
private val splitDot = Regex("""\s*\.\s*(?=\w)""")

/** The code of a source [text], with each name whole however its lines split it. */
private fun code(text: String): String = Code(text).read().replace(splitDot, ".")

/** A file's package and the names of ours its [code] mentions. */
private fun parse(code: String): Pair<String, List<String>> {
    val name = requireNotNull(declaration.find(code)) { "A source file declares no package" }.groupValues[1]
    return name to reference.findAll(code.replaceFirst(declaration, "")).map { it.value }.toList()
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
