package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.turn.Input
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

/**
 * The random bot's command line, `[runs] [adventure] [--seed-prefix=<prefix>]`: [runs] runs of every adventure
 * [listAdventures] lists, or of the one named, each adventure's runs from seeds numbered after the prefix from 0
 * (`bot` when none is named, or an empty one), each started by the [StartRun] that [startRun] gives for those seeds,
 * answered through [answerDecision] and played again through [replayRun]. Of each adventure it tells how many runs
 * stopped in each scene, the defeats, the scenes no run entered and the failures, and the first five failures with
 * their seed and inputs on the error stream.
 */
class BotCommandLine(
    private val listAdventures: ListAdventures,
    private val startRun: (SeedSource) -> StartRun,
    private val answerDecision: AnswerDecision,
    private val replayRun: ReplayRun,
) {
    /**
     * Plays as [args] ask, writing each line of the reports to [out] and each failure and refusal to [err]. Gives the
     * exit code: 0 when every run played well, 1 when one failed or an adventure could not be opened, and 2 when the
     * arguments are refused.
     */
    fun run(args: List<String>, out: (String) -> Unit, err: (String) -> Unit): Int {
        val (flags, words) = args.partition { it.startsWith("--") }
        flags.firstOrNull { !it.startsWith(PREFIX) }?.let { flag ->
            err(refusal(flag))
            return 2
        }
        val runs = words.getOrNull(0)?.let { it.toIntOrNull()?.takeIf { runs -> runs >= 1 } ?: return refusedRuns(it, err) } ?: RUNS
        val prefix = flags.firstOrNull { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.ifEmpty { null } ?: "bot"
        var code = 0
        for (adventure in listAdventures().filter { words.size < 2 || it.value == words[1] }) {
            val bot = RandomBot(startRun(NumberedSeeds(prefix)), answerDecision, replayRun, LIMIT)
            code = when (val tested = bot.test(adventure, runs)) {
                is Tested.Reported -> told(adventure.value, runs, tested.report, out, err)
                is Tested.Refused -> 1.also { tested.issues.forEach { err(it.toString()) } }
            }.coerceAtLeast(code)
        }
        return code
    }

    private fun refusedRuns(written: String, err: (String) -> Unit): Int {
        err("The runs must be a whole number from 1, not $written")
        return 2
    }

    private fun told(adventure: String, runs: Int, report: Report, out: (String) -> Unit, err: (String) -> Unit): Int {
        val endings = JsonObject(report.endings.entries.associate { (scene, count) -> (scene?.toString() ?: "none") to JsonPrimitive(count) })
        out("$adventure: $runs runs")
        out("  Final scenes: $endings")
        out("  Party defeats: ${report.defeats}")
        out("  Unvisited scenes: ${report.unvisited.joinToString(", ").ifEmpty { "none" }}")
        out("  Failures: ${report.failures.size}")
        for (failure in report.failures.take(TOLD)) {
            err("  ${failure.seed}: ${failure.outcome.problem}\n    Inputs: ${JsonArray(failure.inputs.map { it.json })}")
        }
        return if (report.failures.isEmpty()) 0 else 1
    }
}

/** Why the command line refuses [flag]: an option only the D&D bot plays (its tactics, rests, endings, difficulty and their check), or none it knows. */
private fun refusal(flag: String): String =
    if (flag in listOf("--smart", "--rests", "--avoid-endings", "--check") || flag.startsWith("--difficulty=")) {
        "$flag is not played yet: it is the D&D bot's"
    } else {
        "Unknown option $flag"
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

/** An input as the report writes it: the bot's start, which chooses no setting, or an answer to a decision. */
private val Input.json: JsonObject
    get() = when (this) {
        is Input.Start -> JsonObject(mapOf("kind" to JsonPrimitive("start")))
        is Input.Answer -> JsonObject(
            mapOf("kind" to JsonPrimitive("answer"), "decisionId" to JsonPrimitive(decision), "optionId" to JsonPrimitive(option.value)),
        )
    }
