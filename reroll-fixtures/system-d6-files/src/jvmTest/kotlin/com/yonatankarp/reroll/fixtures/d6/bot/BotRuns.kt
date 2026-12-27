package com.yonatankarp.reroll.fixtures.d6.bot

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.bot.BotRun
import com.yonatankarp.reroll.bot.Outcome
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Report
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.fixtures.d6.yaml.PACKS
import com.yonatankarp.reroll.fixtures.d6.yaml.anAdventure
import com.yonatankarp.reroll.fixtures.d6.yaml.d6Adventures
import com.yonatankarp.reroll.fixtures.d6.yaml.repository
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.io.path.readLines

/** A scene whose one choice leads to a scene whose one choice is closed: every run comes to a dead end there. */
private const val DEAD_END = """
- id: start
  text: Start.
  choices:
    - { label: Go, effects: [{ kind: goto, scene: stuck }] }
- id: stuck
  text: Stuck.
  choices:
    - { label: Hidden, when: { kind: flag, flag: never }, effects: [{ kind: goto, scene: end }] }
- { id: end, text: End. }
"""

/** A scene whose one open choice leads back to it: no run ever ends. */
private const val LOOP = """
- id: start
  text: Start.
  choices:
    - { label: Loop, effects: [{ kind: goto, scene: start }] }
    - { label: Hidden, when: { kind: flag, flag: never }, effects: [{ kind: goto, scene: end }] }
- { id: end, text: End. }
"""

/** One group of the recorded runs: [runs] runs of [adventure] from the seeds after [prefix], answering at most [limit]. */
internal data class Played(val adventure: String, val limit: Int, val prefix: String, val runs: Int)

/** The recorded rows of each group, each run's and then its report's, as written. */
internal val recorded: Map<Played, List<String>> by lazy {
    recordedGroups(repository.resolve("kotlin/testing/bot/d6.tsv").readLines().filterNot { it.startsWith("#") })
}

/** [rows] cut into their groups, each ending at its report; a row after the last report, or a group twice, is refused. */
internal fun recordedGroups(rows: List<String>): Map<Played, List<String>> {
    val groups = mutableMapOf<Played, List<String>>()
    var pending = mutableListOf<String>()
    for (row in rows) {
        pending += row
        val cells = row.split("\t")
        if (cells[0] == "report") {
            val played = Played(cells[1], cells[2].toInt(), cells[3], cells[4].toInt())
            require(played !in groups) { "The group $played is recorded twice" }
            groups[played] = pending
            pending = mutableListOf()
        }
    }
    require(pending.isEmpty()) { "Rows after the last report belong to no group: $pending" }
    return groups
}

/** Where the adventure is read from, and its id there: a d6 pack as it ships, or one of the three small adventures. */
private fun sourceOf(adventure: String): Pair<ContentSource, PluginId> = when (adventure) {
    "dead-end" -> d6Adventures(anAdventure(mapOf("scenes.yaml" to DEAD_END)), "plugins") to PluginId.of("a")
    "loop" -> d6Adventures(anAdventure(mapOf("scenes.yaml" to LOOP)), "plugins") to PluginId.of("a")
    // The story of an adventure that writes none of its own starts at a scene with no choices, and ends there.
    "at-once" -> d6Adventures(anAdventure(emptyMap()), "plugins") to PluginId.of("a")
    else -> d6Adventures(repository, PACKS) to PluginId.of(adventure)
}

/** The rows the bot plays for [played], written as the recorded rows are. */
internal fun botRows(played: Played): List<String> {
    val (source, adventure) = sourceOf(played.adventure)
    val bot = RandomBot(StartRunService(source, SeedsAfter(played.prefix), autosave = null), AnswerDecisionService(autosave = null), ReplayRunService, played.limit)
    val report = when (val tested = bot.test(adventure, played.runs)) {
        is Tested.Reported -> tested.report
        is Tested.Refused -> error("Refused: ${tested.issues}")
    }
    return report.runs.map { it.row(played) } + report.row(played)
}

private fun BotRun.row(played: Played): String {
    val answers = inputs.map { input ->
        when (input) {
            is Input.Start -> null
            is Input.Answer -> input.option.value
        }
    }
    val (word, scene) = when (val outcome = outcome) {
        is Outcome.Ended -> when (outcome.reason) {
            EndReason.Ending -> "ending"
            EndReason.Defeat -> "defeat"
            EndReason.DeadEnd -> "deadEnd"
        } to outcome.scene
        is Outcome.DeadEnd -> "deadEnd" to outcome.scene
        is Outcome.TooLong -> "tooLong" to outcome.scene
        is Outcome.Broke -> "broke" to null
    }
    return listOf("run", played.adventure, played.limit, seed, word, scene ?: "none", answers.filterNotNull().joinToString(" "))
        .joinToString("\t")
}

private fun Report.row(played: Played): String {
    val endings = endings.entries.joinToString(",", "{", "}") { (scene, count) -> "\"${scene ?: "none"}\":$count" }
    val failures = failures.joinToString("; ") { "${it.seed}: ${it.outcome.problem()}" }
    return listOf("report", played.adventure, played.limit, played.prefix, played.runs, endings, defeats, failures, unvisited.joinToString(" "))
        .joinToString("\t")
}

// What went wrong with a failed run, in the words its report gives.
private fun Outcome.problem(): String = when (this) {
    is Outcome.Ended -> when (val replay = replay) {
        Outcome.Ended.Replay.Same -> "none"
        Outcome.Ended.Replay.Diverged -> "Replay diverged"
        is Outcome.Ended.Replay.Refused -> replay.said
    }
    is Outcome.DeadEnd -> "deadEnd at scene ${scene ?: "none"}"
    is Outcome.TooLong -> "tooLong at scene ${scene ?: "none"}"
    is Outcome.Broke -> said
}
