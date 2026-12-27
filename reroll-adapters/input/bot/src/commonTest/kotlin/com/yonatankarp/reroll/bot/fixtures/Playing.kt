package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Report
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.fixtures.play.Answering
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.turn.Input

/** The adventure the bot is set to test. */
internal val TRAIL: PluginId = PluginId.of("trail")

/** A bot that plays [trail] from the seeds `bot-0` on, answering through [answers] and playing again through [replays]. */
internal fun aBotOn(
    trail: Trail,
    limit: Int = 300,
    answers: AnswerDecision = Answering,
    replays: ReplayRun = ReplaysTheSame,
): RandomBot = RandomBot(OpensTrail(trail, SeedsAfter("bot")), answers, replays, limit)

/** What the bot reported of [runs] runs. */
internal fun RandomBot.reported(runs: Int = 1): Report = when (val tested = test(TRAIL, runs)) {
    is Tested.Reported -> tested.report
    is Tested.Refused -> error("Refused: ${tested.issues}")
}

/** The start, then the answer to each decision `scene:<place>` with the option named, in turn. */
internal fun inputs(vararg answers: Pair<String, String>): List<Input> =
    listOf(START) + answers.map { (place, option) -> Input.Answer("scene:$place", Option.Id(option)) }
