package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.SuggestAnswer
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.story.state.EndReason

/**
 * A player that answers every decision with one of its options at random, to test an adventure: it plays runs of
 * it, each started with the options chosen for its rule system's [settings] (none unless asked) and played until the
 * story ends or the bot has answered [limit] decisions, then plays each run that ended again from its seed and
 * inputs, to see that it comes out the same. Given [tactics], it plays sensibly: it answers each decision the rule
 * system's tactics suggest an answer to with that answer, and only the rest at random. It never takes a rest a scene
 * offers, so its runs measure the adventure as written, unless asked to [rest], when it takes the last one offered, the
 * longest, wherever a scene offers one; nor what a scene lets it do between its choices from a sheet, as changing gear.
 * Its picks, and whatever the tactics draw, come from dice of its own, seeded from the run's seed, so they never
 * disturb the run's own rolls and the same seed picks the same way.
 */
class RandomBot(
    private val startRun: StartRun,
    private val answerDecision: AnswerDecision,
    private val replayRun: ReplayRun,
    private val limit: Int,
    private val settings: Map<SystemSetting.Id, Option.Id> = emptyMap(),
    private val tactics: SuggestAnswer? = null,
    private val rest: Boolean = false,
) {
    init {
        require(limit >= 0) { "A bot can't answer $limit decisions" }
    }

    /** [runs] runs of [adventure], each from the seed its start takes, and what they found; or why it can't be played. */
    fun test(adventure: PluginId, runs: Int): Tested {
        require(runs >= 1) { "A bot can't test an adventure in $runs runs" }
        val sessions = List(runs) {
            when (val started = startRun(adventure, settings)) {
                is Started.Playing -> started.session
                is Started.Refused -> return Tested.Refused(started.issues)
            }
        }
        return Tested.Reported(Report(sessions.map(::play), sessions.first().scenes))
    }

    private fun play(start: Session): BotRun {
        val dice = SeededDice(RngState.fromSeed("${start.seed}:bot"))
        var session = start
        repeat(limit) {
            val decision = session.pending ?: return BotRun(session.seed, session.inputs, stopped(session))
            val rests = session.rests.map { it.option }
            val choices = decision.options.filter { it.id !in rests && it.id !in session.actions }
            val option = rests.lastOrNull()?.takeIf { rest } ?: tactics?.invoke(session, dice)
                ?: choices[dice.below(choices.size)].id
            session = when (val answered = answerDecision(session, option)) {
                is Answered.Next -> answered.session
                is Answered.Refused -> return BotRun(session.seed, session.inputs, Outcome.Broke(answered.reason.said))
            }
        }
        return BotRun(session.seed, session.inputs, stopped(session))
    }

    // A session waits on a decision only while its story goes on, so one that has not ended still waited.
    private fun stopped(session: Session): Outcome.Played = when (val reason = session.ended) {
        null -> Outcome.TooLong(session.standsIn, session.visited)
        EndReason.DeadEnd -> Outcome.DeadEnd(session.standsIn, session.visited)
        EndReason.Ending, EndReason.Defeat -> Outcome.Ended(reason, session.standsIn, session.visited, replayed(session))
    }

    // The run played again is the same run when its save is: the same seed, inputs and what each brought about. What
    // the last input told is the session's, not the run's: a session loaded from a save has told nothing yet.
    private fun replayed(session: Session): Outcome.Ended.Replay = when (val replayed = replayRun(session)) {
        is Replayed.Again -> if (replayed.session.saved() == session.saved()) Outcome.Ended.Replay.Same else Outcome.Ended.Replay.Diverged
        is Replayed.Refused -> Outcome.Ended.Replay.Refused(replayed.reason.said)
    }
}
