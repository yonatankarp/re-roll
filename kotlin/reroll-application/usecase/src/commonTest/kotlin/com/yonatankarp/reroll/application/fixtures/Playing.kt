package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.fixtures.adventure.echoingHall
import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Step

internal val LIGHTHOUSE = PluginId.of("lighthouse")
internal val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")
internal val PARLOUR = PluginId.of("parlour")
internal val HAUNTED_HOUSE = PluginId.of("haunted-house")
internal val HALL = PluginId.of("echoing-hall")

/** Saves of runs under d6, kept in memory. */
internal typealias D6Saves = KeptSaves<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>

/**
 * The lighthouse set out under d6 with [plugins], none unless given, its runs saved in [saves] and shown through the
 * chronicle.
 */
internal fun theLighthouse(saves: D6Saves = D6Saves(), plugins: List<PluginStamp> = emptyList()) =
    BoundTable(LIGHTHOUSE, Game(D6System, lighthouse), saves, Chronicle, NOTHING_SHOWN, plugins)

/**
 * The goblin ambush set out under d6, its runs saved in [saves] and shown through [view], the chronicle unless given,
 * its scenes as [THE_AMBUSH_SHOWN] shows them.
 */
internal fun theAmbush(saves: D6Saves = D6Saves(), view: SystemView<D6State, D6Frame, ChooseCost, LuckChanged> = Chronicle) =
    BoundTable(GOBLIN_AMBUSH, Game(D6System, goblinAmbush), saves, view, THE_AMBUSH_SHOWN)

/** The parlour set out under the house's rules, which show nothing. */
internal fun theParlour(): Table = BoundTable(
    PARLOUR, Game(HouseRules, parlour), KeptSaves<Paced, Nothing, Nothing, Nothing, Nothing>(),
    ShowsNothing<Paced, Nothing, Nothing, Nothing>(), NOTHING_SHOWN,
)

/** The haunted house set out under d6, its runs saved in [saves] and shown through the chronicle. */
internal fun theHouse(saves: D6Saves = D6Saves()) = BoundTable(HAUNTED_HOUSE, Game(D6System, hauntedHouse), saves, Chronicle, NOTHING_SHOWN)

/** The echoing hall set out under d6, its runs saved in [saves] and shown through the chronicle. */
internal fun theHall(saves: D6Saves = D6Saves()) = BoundTable(HALL, Game(D6System, echoingHall), saves, Chronicle, NOTHING_SHOWN)

/**
 * A shelf of the lighthouse, the goblin ambush, the parlour, the haunted house and the echoing hall, each ready to
 * play, the runs under d6 all saved in [saves].
 */
internal fun theShelf(saves: D6Saves = D6Saves()) = Shelf(
    LIGHTHOUSE to Opened.Ready(theLighthouse(saves)),
    GOBLIN_AMBUSH to Opened.Ready(theAmbush(saves)),
    PARLOUR to Opened.Ready(theParlour()),
    HAUNTED_HOUSE to Opened.Ready(theHouse(saves)),
    HALL to Opened.Ready(theHall(saves)),
)

/** The run under way, or a failure naming why it is not. */
internal val Started.session: Session
    get() = when (this) {
        is Started.Playing -> session
        is Started.Refused -> error("No run started: ${issues.joinToString()}")
    }

/** The session played again, or a failure naming the answer refused. */
internal val Replayed.session: Session
    get() = when (this) {
        is Replayed.Again -> session
        is Replayed.Refused -> error("The replay was refused: ${reason.said}")
    }

/** Why the replay was refused, or none when it was played to the end. */
internal val Replayed.refusal: Step.Refused?
    get() = when (this) {
        is Replayed.Again -> null
        is Replayed.Refused -> reason
    }

/**
 * A run of [adventure] from [shelf], the shelf of every adventure unless given, started from [seed] with the options
 * [settings] chose.
 */
internal fun aRunOf(
    adventure: PluginId,
    seed: String,
    settings: Map<SystemSetting.Id, Option.Id> = emptyMap(),
    shelf: ContentSource = theShelf(),
): Session = StartRunService(shelf, FixedSeeds(seed), autosave = null)(adventure, settings).session

/** This session carried on by answering with each of [options] in turn. */
internal fun Session.answering(vararg options: String): Session = options.fold(this) { session, option ->
    when (val answered = AnswerDecisionService(autosave = null)(session, Option.Id(option))) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("The answer $option was refused: ${answered.reason.said}")
    }
}
