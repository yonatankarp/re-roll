package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.TryChoice
import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.SuggestAnswer
import com.yonatankarp.reroll.bot.BotCommandLine
import com.yonatankarp.reroll.bot.DefeatBand
import com.yonatankarp.reroll.fixtures.play.Answering
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.story.state.EndReason

/** What a command line wrote, each line to [out] or to [err], and the [code] it exited with. */
internal data class Ran(val out: List<String>, val err: List<String>, val code: Int)

/**
 * The command line run with [args] over the adventures [trails], listed in their order, opened by [opens], with
 * [tactics] to suggest answers, and `--check` holding them to [bands], or to those of the bands file `--bands=` names
 * among [bandsFiles], by path, where they are handed, each band's difficulty checked to be one of [difficulties] where
 * they are handed.
 */
internal fun ranWith(
    vararg args: String,
    trails: Map<String, Trail>,
    opens: (String) -> StartRun = { OpensTrails(trails, SeedsAfter(it)) },
    answers: AnswerDecision = Answering,
    replays: ReplayRun = ReplaysTheSame,
    tactics: SuggestAnswer = Suggesting(emptyMap()),
    bands: List<DefeatBand> = emptyList(),
    tryChoice: TryChoice? = null,
    bandsFiles: Map<String, String>? = null,
    difficulties: List<String>? = null,
): Ran {
    val out = mutableListOf<String>()
    val err = mutableListOf<String>()
    val code = BotCommandLine(Shelf(trails.keys.toList()), opens, answers, replays, tactics, bands, tryChoice, bandsFiles?.let { files -> files::get }, difficulties?.let(::offering)).run(args.toList(), out::add, err::add)
    return Ran(out, err, code)
}

/** Settings for every adventure: a difficulty of [difficulties], the first played when none is chosen. */
private fun offering(difficulties: List<String>): SettingsFor = object : SettingsFor {
    override fun invoke(adventure: PluginId): Offered = Offered.Settings(
        listOf(SystemSetting(SystemSetting.Id("difficulty"), "Difficulty", difficulties.map { Option(Option.Id(it), it) }, Option.Id(difficulties.first()))),
    )
}

/** A start whose one choice, `0`, leads to a scene where the story comes to a dead end, before an `end` no way reaches. */
internal fun aDeadEnd(): Trail = Trail(
    listOf(
        "start" to Place.Fork(listOf("0" to "stuck")),
        "stuck" to Place.End(EndReason.DeadEnd),
        "end" to Place.End(EndReason.Ending),
    ),
)

/** What the command line tells of a run of a dead end from [seed] that failed. */
internal fun deadEndFailure(seed: String): String =
    "  $seed: deadEnd at scene stuck\n    Inputs: [{\"kind\":\"start\"},{\"kind\":\"answer\",\"decisionId\":\"scene:start\",\"optionId\":\"0\"}]"
