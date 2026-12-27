package com.yonatankarp.reroll.tools.architecture

/**
 * The opt-in that marks what plays a session's run on (`port.input.play.PlaysTheRun`). The compiler refuses calling a
 * member it marks without opting in; these rules keep the opting in to the use cases, so a driver plays a run only
 * through them.
 */
internal const val PLAYS_THE_RUN = "PlaysTheRun"

/** The build script that may opt into [PLAYS_THE_RUN] for its module's main code: the use cases'. */
internal const val USE_CASES_BUILD = "$USE_CASES/build.gradle.kts"

/** Where main code may name [PLAYS_THE_RUN]: all of [module], or only its package [inPackage]; [why] says why. */
internal class MayPlay(val module: String, val inPackage: String?, val why: String)

/**
 * Where main code may name [PLAYS_THE_RUN]. Everywhere else it is refused, and so is turning off the compiler's
 * opt-in errors (an `OPT_IN_` diagnostic suppressed). Tests may opt in, to play the sessions they fake by hand.
 */
internal val playsTheRun = listOf(
    MayPlay("reroll-application/port", null, "declares it, on the session's members it marks"),
    MayPlay(USE_CASES, null, "the use cases play a run on; the drivers call them to"),
    MayPlay(
        HARNESS, "$ROOT.headless.replay",
        "ReloadedAndReplayed, the harness's determinism check, compares a run's save with the save of the run taken up again; the harness never ships",
    ),
    MayPlay("reroll-fixtures/test-kit", null, "the fakes tests answer their hand-made sessions with; nothing that ships depends on it"),
)

/** Whether main code of [module] in package [inPackage] may name [PLAYS_THE_RUN]. */
internal fun mayPlayTheRun(module: String, inPackage: String): Boolean =
    playsTheRun.any { it.module == module && (it.inPackage == null || it.inPackage == inPackage) }

/** The opt-in's name, as code names it: an annotation, an import, a class reference. */
private val playsTheRunNamed = Regex("""\b$PLAYS_THE_RUN\b""")

/** A compiler diagnostic of opting in (`OPT_IN_USAGE_ERROR` and its kin), as a suppress or a compiler argument names it. */
private val optInDiagnostic = Regex("""\bOPT_IN_\w*""")

/** A character written as its Unicode escape, `\\u` and four hex digits. */
private val unicodeEscape = Regex("""\\u([0-9a-fA-F]{4})""")

/** Where a suppress's arguments open. */
private val suppress = Regex("""@(?:file:)?(?:kotlin\.)?Suppress\s*\(""")

/** `Suppress` under another name, an import alias or a typealias, which [suppress] would not find. */
private val suppressRenamed = Regex("""\bimport\s+kotlin\.Suppress\s+as\s+\w+|\btypealias\s+\w+\s*=\s*(?:kotlin\.)?Suppress\b""")

/** What a suppress's arguments hold besides plain string literals, its `names =` and an array's brackets and commas. */
private val plain = Regex("""names\s*=|"\w*"|[\[\],\s]""")

/**
 * What the main code of [graph] names that plays a session's run on, as `package -> name`, sorted: [PLAYS_THE_RUN]
 * where [mayPlayTheRun] does not let it, in its code; anywhere an `OPT_IN_` diagnostic, which only a suppress names, in
 * a text, its Unicode escapes read, so turning the compiler's opt-in errors off; and anywhere a suppress whose arguments
 * are not plain string literals (a concatenation, a constant, a template), which would hide the name it suppresses, or
 * that renames `Suppress` (an import alias, a typealias), so such a suppress would go unseen.
 */
internal fun playsTheRunNamed(graph: PackageGraph): List<String> = graph.uncommented.flatMap { (module, texts) ->
    texts.flatMap { written ->
        val text = unicodeEscape.replace(written) { it.groupValues[1].toInt(16).toChar().toString() }
        val code = code(written)
        val inPackage = parse(code).first
        val opts = if (mayPlayTheRun(module, inPackage)) emptySequence() else playsTheRunNamed.findAll(code).map { it.value }
        val hidden = suppressed(text).filter { plain.replace(it, "").isNotEmpty() }.map { "Suppress($it)" }
        val renamed = suppressRenamed.findAll(code).map { it.value }
        (opts + optInDiagnostic.findAll(text).map { it.value } + hidden + renamed).map { "$inPackage -> $it" }
    }
}.distinct().sorted()

/** The arguments of each suppress in [text], up to the parenthesis that closes it. */
private fun suppressed(text: String): Sequence<String> = suppress.findAll(text).map { opened ->
    var depth = 1
    var at = opened.range.last + 1
    while (at < text.length && depth > 0) {
        if (text[at] == '(') depth++
        if (text[at] == ')') depth--
        at++
    }
    text.substring(opened.range.last + 1, at - 1)
}

/**
 * What the build scripts name that plays a session's run on, [scripts] being each script's text by its path under the build's root
 * (`settings.gradle.kts`, `build.gradle.kts`, each module's, `gradle.properties`): any but [USE_CASES_BUILD] naming
 * [PLAYS_THE_RUN], and any naming an `OPT_IN_` diagnostic, comments left out, as `path -> name`, sorted; none when only
 * the use cases opt in.
 */
// shortcut: a name split across a concatenation ("Plays" + "TheRun") is not seen; parse the scripts if one ever is. Nor
// is a call by reflection, a binary plugin from a repository (buildscript classpath) or an init script outside the
// repository, nor the harness wiring an opted-in test-kit fake into its main code: no text check can stop these. The rules stop honest mistakes; review catches a deliberate bypass.
fun buildScriptOptIns(scripts: Map<String, String>): List<String> = scripts
    .flatMap { (path, text) ->
        val uncommented = uncommented(text)
        val opts = if (path == USE_CASES_BUILD) emptySequence() else playsTheRunNamed.findAll(uncommented)
        (opts + optInDiagnostic.findAll(uncommented))
            .map { "$path -> ${it.value}" }
    }
    .distinct().sorted()
    .let { if (it.isEmpty()) emptyList() else listOf("Only $USE_CASES_BUILD may opt into $PLAYS_THE_RUN, and no build script may turn off an opt-in error: " + it.joinToString("; ")) }
