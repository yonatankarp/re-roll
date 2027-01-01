package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.SuggestAnswer
import com.yonatankarp.reroll.application.port.input.play.TryChoice
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.scene.Scene
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The runs played of each adventure when the command line names no number. */
private const val RUNS = 500

/** The decisions answered in a run at most: a long adventure played to its end takes over a thousand. */
private const val LIMIT = 5000

/** The failures told of each adventure at most. */
private const val TOLD = 5

/** The option that names the seeds' prefix. */
private const val PREFIX = "--seed-prefix="

/** The option that has every run played with its rule system's tactics. */
private const val SMART = "--smart"

/** The option that has every run rest wherever a scene allows. */
private const val RESTS = "--rests"

/** The option that has every run keep clear of choices that end the adventure while another carries it on. */
private const val AVOID_ENDINGS = "--avoid-endings"

/** The option that names the difficulty every run starts at. */
private const val DIFFICULTY = "--difficulty="

/** The option that plays every defeat band and tells whether each adventure's defeats fall within it. */
private const val CHECK = "--check"

/** The option that names a bands file whose defeat bands `--check` plays in place of those set. */
private const val BANDS = "--bands="

/** The setting a difficulty is chosen for. */
private val DIFFICULTY_SETTING = SystemSetting.Id("difficulty")

/**
 * The bot's command line, `[runs] [adventure] [--seed-prefix=<prefix>] [--difficulty=<option>] [--smart] [--rests] [--check] [--bands=<file>]`: [runs] runs
 * of every adventure [listAdventures] lists, in the order it lists them (by title), or of the one named, each
 * adventure's runs from seeds numbered after the prefix from 0 (`bot` when none is named, or an empty one), each
 * started at the difficulty named (none chosen when none is named, or a blank one) by the [StartRun] that [startRun]
 * gives for that prefix, answered through [answerDecision], with [suggestAnswer]'s tactics where they suggest an
 * answer under `--smart`, resting wherever a scene allows under `--rests`, and played again through [replayRun]. Of
 * each adventure it tells how many runs stopped in each scene, the defeats and how many fell in each scene, the scenes no run entered and the
 * failures, and the first five failures with their seed and inputs on the error stream.
 *
 * `--check` plays, in their order, the [bands] of every adventure or of the one named, or under `--bands=<file>` those
 * the bands file [readBands] reads at that path lists in their place, each at its difficulty with the tactics and seeds
 * after the prefix, resting wherever a scene allows under `--rests` and keeping clear of endings under
 * `--avoid-endings` as plain runs do, and tells first the seeds' prefix and whether endings were avoided, then of each
 * band whether it passed: no run failed and its defeats fall within the band. With no bands it is refused, and so is
 * `--difficulty=`, since each band names its own, and `--bands=` where no bands file can be read, or anywhere but
 * under `--check`. Before
 * any is played, a band whose difficulty is not one of the options [settingsFor] gives its adventure's rule system, or
 * one of a bands file whose adventure is not listed, is refused, each named by its place in the bands, counted from 1.
 */
class BotCommandLine(
    private val listAdventures: ListAdventures,
    private val startRun: (prefix: String) -> StartRun,
    private val answerDecision: AnswerDecision,
    private val replayRun: ReplayRun,
    private val suggestAnswer: SuggestAnswer,
    private val bands: List<DefeatBand> = emptyList(),
    private val tryChoice: TryChoice? = null,
    private val readBands: ((String) -> String?)? = null,
    private val settingsFor: SettingsFor? = null,
) {
    /**
     * Plays as [args] ask, writing each line of the reports to [out] and each failure and refusal to [err], an adventure's refusals after its id. Gives the
     * exit code: 0 when every run played well, 1 when one failed, an adventure could not be opened or, under `--check`,
     * a band was missed or the adventure of a band set is not listed, and 2 when the arguments are refused, an adventure
     * named that is not listed among them or, under `--check`, has no band, a difficulty is written, the bands file is missing or refused, or a
     * band has a difficulty its rule system does not offer or, read from a bands file, an adventure not listed, so a
     * name written wrong never passes having played nothing.
     */
    fun run(args: List<String>, out: (String) -> Unit, err: (String) -> Unit): Int {
        val (flags, words) = args.partition { it.startsWith("--") }
        val bandsFile = flags.firstOrNull { it.startsWith(BANDS) }?.removePrefix(BANDS)?.takeIf { readBands != null }
        flags.firstOrNull {
            !it.startsWith(PREFIX) && !it.startsWith(DIFFICULTY) && it != SMART && it != RESTS && it != AVOID_ENDINGS &&
                (it != CHECK || (bands.isEmpty() && bandsFile == null)) && (!it.startsWith(BANDS) || bandsFile == null)
        }?.let { flag ->
            err(refusal(flag))
            return 2
        }
        if (bandsFile != null && CHECK !in flags) {
            err("$BANDS names the bands --check plays, so it is read only under --check")
            return 2
        }
        if (CHECK in flags && flags.any { it.startsWith(DIFFICULTY) }) {
            err("$DIFFICULTY is refused under --check, which plays each band at the difficulty it names")
            return 2
        }
        val checking = if (bandsFile == null) bands else bandsRead(bandsFile, err) ?: return 2
        val runs = words.getOrNull(0)?.let { runsWritten(it) ?: return refusedRuns(it, err) } ?: RUNS
        val prefix = flags.firstOrNull { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.ifEmpty { null } ?: "bot"
        val settings = flags.firstOrNull { it.startsWith(DIFFICULTY) }?.removePrefix(DIFFICULTY)?.ifBlank { null }
            ?.let { mapOf(DIFFICULTY_SETTING to Option.Id(it)) }.orEmpty()
        val listed = listAdventures().map { it.id }
        val chosen = listed.filter { words.size < 2 || it.value == words[1] }
        if (chosen.isEmpty() && words.size >= 2) {
            err("No adventure is named ${words[1]}; the adventures are ${listed.joinToString(", ").ifEmpty { "none" }}")
            return 2
        }
        val avoiding = tryChoice.takeIf { AVOID_ENDINGS in flags }
        if (CHECK in flags) return checked(checking, bandsFile, runs, listed, words.getOrNull(1), prefix, RESTS in flags, avoiding, out, err)
        var code = 0
        for (adventure in chosen) {
            val tactics = suggestAnswer.takeIf { SMART in flags }
            val bot = RandomBot(startRun(prefix), answerDecision, replayRun, LIMIT, settings, tactics, rest = RESTS in flags, tryChoice = avoiding)
            code = when (val tested = bot.test(adventure, runs)) {
                is Tested.Reported -> told(adventure.value, runs, tested.report, out, err)
                is Tested.Refused -> 1.also { tested.issues.forEach { err("${adventure.value}: $it") } }
            }.coerceAtLeast(code)
        }
        return code
    }

    /** The bands the file at [path] lists, or none, told on [err], when it cannot be read or is refused. */
    private fun bandsRead(path: String, err: (String) -> Unit): List<DefeatBand>? {
        val written = readBands?.invoke(path) ?: return null.also { err("No bands file can be read at $path") }
        return try {
            bandsOf(written)
        } catch (refused: IllegalArgumentException) {
            null.also { err("$path: ${refused.message}") }
        }
    }

    private fun checked(
        bands: List<DefeatBand>,
        bandsFile: String?,
        runs: Int,
        listed: List<PluginId>,
        named: String?,
        prefix: String,
        rest: Boolean,
        avoiding: TryChoice?,
        out: (String) -> Unit,
        err: (String) -> Unit,
    ): Int {
        val numbered = bands.withIndex().filter { (_, band) -> named == null || band.adventure.value == named }
        if (numbered.isEmpty()) {
            err("No defeat bands are set for $named")
            return 2
        }
        val refused = numbered.mapNotNull { (at, band) -> refusal(band, listed, bandsFile)?.let { "${bandsFile?.let { "$it: " }.orEmpty()}Band ${at + 1}: $it" } }
        if (refused.isNotEmpty()) {
            refused.forEach(err)
            return 2
        }
        out("Seeds after $prefix, endings ${if (avoiding == null) "not avoided" else "avoided"}")
        var code = 0
        for (band in numbered.map { it.value }) {
            val adventure = band.adventure.value
            if (band.adventure !in listed) {
                err("$adventure is not listed, so its defeat band is not checked")
                code = 1
                continue
            }
            val settings = mapOf(DIFFICULTY_SETTING to band.difficulty)
            val bot = RandomBot(startRun(prefix), answerDecision, replayRun, LIMIT, settings, suggestAnswer, rest, avoiding)
            when (val tested = bot.test(band.adventure, runs)) {
                is Tested.Reported -> {
                    val report = tested.report
                    val passed = report.failures.isEmpty() && band.holds(report.defeats, runs)
                    out(
                        "${if (passed) "ok  " else "FAIL"} $adventure ${band.difficulty.value}: ${percent(report.defeats, runs)}% defeats " +
                            "(band ${band.low}-${band.high}%), ${report.failures.size} failures",
                    )
                    if (!passed) code = 1
                }
                is Tested.Refused -> {
                    tested.issues.forEach { err("$adventure: $it") }
                    code = 1
                }
            }
        }
        return code
    }

    /**
     * Why [band] cannot be checked as written, or none: its adventure not [listed] where it is read from [bandsFile], or
     * its difficulty not one its adventure's rule system offers, where the adventure opens to say.
     */
    private fun refusal(band: DefeatBand, listed: List<PluginId>, bandsFile: String?): String? {
        val adventure = band.adventure.value
        if (band.adventure !in listed) return "$adventure is not listed".takeIf { bandsFile != null }
        val offered = settingsFor?.invoke(band.adventure) as? Offered.Settings ?: return null
        val difficulties = offered.settings.firstOrNull { it.id == DIFFICULTY_SETTING }?.options.orEmpty().map { it.id.value }
        return "${band.difficulty.value} is not a difficulty of $adventure; the difficulties are ${difficulties.joinToString(", ").ifEmpty { "none" }}"
            .takeIf { band.difficulty.value !in difficulties }
    }

    private fun refusedRuns(written: String, err: (String) -> Unit): Int {
        err("The runs must be a whole number from 1 to ${Int.MAX_VALUE}, not $written")
        return 2
    }

    private fun told(adventure: String, runs: Int, report: Report, out: (String) -> Unit, err: (String) -> Unit): Int {
        val endings = byScene(report.endings)
        out("$adventure: $runs runs")
        out("  Final scenes: $endings")
        out("  Party defeats: ${report.defeats}")
        out("  Defeats by scene: ${byScene(report.defeatsByScene)}")
        out("  Unvisited scenes: ${report.unvisited.joinToString(", ").ifEmpty { "none" }}")
        out("  Failures: ${report.failures.size}")
        for (failure in report.failures.take(TOLD)) {
            err("  ${failure.seed}: ${failure.outcome.problem}\n    Inputs: ${JsonArray(failure.inputs.map { it.json })}")
        }
        return if (report.failures.isEmpty()) 0 else 1
    }
}

/** [counts] by scene as a JSON object in their order, the runs that stopped before any scene under `none`. */
private fun byScene(counts: Map<Scene.Id?, Int>): JsonObject =
    JsonObject(counts.entries.associate { (scene, count) -> (scene?.toString() ?: "none") to JsonPrimitive(count) })

/** [defeats] of [runs] in percent to one decimal place, a half rounded up: `12.5`, `0.0`. */
internal fun percent(defeats: Int, runs: Int): String {
    val tenths = (2000L * defeats + runs) / (2L * runs)
    return "${tenths / 10}.${tenths % 10}"
}

/**
 * The runs [written] asks for, a whole number from 1 to the most an Int holds, however a number is written: in
 * decimal, signed or not, with a point and an exponent or without (`3`, `+3`, `3.0`, `.3e1`, `1e2`), or whole in
 * hexadecimal, octal or binary after `0x`, `0o` or `0b` (`0x10`), with spaces and line ends around it; or none.
 */
private fun runsWritten(written: String): Int? {
    val text = written.trim { it in LINE_ENDS_AND_SPACES || it.category == CharCategory.SPACE_SEPARATOR }
    val number = RADIX.matchEntire(text)?.let { text.drop(2).toLongOrNull(RADIXES.getValue(text[1].lowercaseChar()))?.toDouble() }
        ?: text.takeIf { DECIMAL.matches(it) }?.toDouble()
    return number?.takeIf { it >= 1 && it <= Int.MAX_VALUE && it % 1.0 == 0.0 }?.toInt()
}

/** A number written in decimal: a sign or none, digits with a point among them or before them, an exponent or none. */
private val DECIMAL = Regex("[+-]?([0-9]+\\.?[0-9]*|\\.[0-9]+)([eE][+-]?[0-9]+)?")

/** A whole number written in hexadecimal, octal or binary, unsigned, after the prefix that names its radix. */
private val RADIX = Regex("0([xX][0-9a-fA-F]+|[oO][0-7]+|[bB][01]+)")

/** The radix each prefix names, by its letter in lower case. */
private val RADIXES = mapOf('x' to 16, 'o' to 8, 'b' to 2)

/** What is dropped around the runs written, beside every space separator. */
private const val LINE_ENDS_AND_SPACES = "\t\n\u000B\u000C\r\u2028\u2029\uFEFF"

/**
 * Why the command line refuses [flag]: an option of the D&D bot it cannot play yet, with what it waits on, or none it
 * knows.
 */
private fun refusal(flag: String): String = when (flag) {
    "--check" -> "--check is not played yet: no defeat bands are set"
    else -> "Unknown option $flag"
}

/** What went wrong with a run that failed, in the words its report gives. */
private val Outcome.problem: String
    get() = when (this) {
        is Outcome.Ended -> when (val replay = replay) {
            Outcome.Ended.Replay.Same -> "Replayed the same"
            Outcome.Ended.Replay.Diverged -> "Replay diverged"
            is Outcome.Ended.Replay.Refused -> replay.said
        }
        is Outcome.DeadEnd -> "deadEnd at scene ${scene ?: "none"}"
        is Outcome.TooLong -> "tooLong at scene ${scene ?: "none"}"
        is Outcome.Broke -> said
    }

/** An input as the report writes it: the bot's start, with the settings it chose if any, or an answer to a decision. */
private val Input.json: JsonObject
    get() = when (this) {
        is Input.Start -> JsonObject(
            mapOf("kind" to JsonPrimitive("start")) +
                settings.takeIf { it.isNotEmpty() }?.let { chosen ->
                    mapOf("settings" to JsonObject(chosen.entries.associate { (setting, option) -> setting.value to JsonPrimitive(option.value) }))
                }.orEmpty(),
        )
        is Input.Answer -> JsonObject(
            mapOf("kind" to JsonPrimitive("answer"), "decisionId" to JsonPrimitive(decision), "optionId" to JsonPrimitive(option.value)),
        )
    }
