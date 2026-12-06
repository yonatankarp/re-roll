package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.content.Opened
import com.yonatankarp.reroll.application.content.StartRun
import com.yonatankarp.reroll.application.content.Started
import com.yonatankarp.reroll.application.play.AnswerDecision
import com.yonatankarp.reroll.application.play.Answered
import com.yonatankarp.reroll.application.play.BoundTable
import com.yonatankarp.reroll.application.play.Session
import com.yonatankarp.reroll.application.play.Table
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.testing.d6.D6System

internal val LIGHTHOUSE = PluginId.of("lighthouse")
internal val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")
internal val PARLOUR = PluginId.of("parlour")
internal val HAUNTED_HOUSE = PluginId.of("haunted-house")

/** The lighthouse set out under d6. */
internal fun theLighthouse(): Table = BoundTable(Game(D6System, lighthouse))

/** The goblin ambush set out under d6. */
internal fun theAmbush(): Table = BoundTable(Game(D6System, goblinAmbush))

/** The parlour set out under the house's rules. */
internal fun theParlour(): Table = BoundTable(Game(HouseRules, parlour))

/** The haunted house set out under d6. */
internal fun theHouse(): Table = BoundTable(Game(D6System, hauntedHouse))

/** A shelf of the lighthouse, the goblin ambush, the parlour and the haunted house, each ready to play. */
internal fun theShelf() = Shelf(
    LIGHTHOUSE to Opened.Ready(theLighthouse()),
    GOBLIN_AMBUSH to Opened.Ready(theAmbush()),
    PARLOUR to Opened.Ready(theParlour()),
    HAUNTED_HOUSE to Opened.Ready(theHouse()),
)

/** The run under way, or a failure naming why it is not. */
internal val Started.session: Session
    get() = when (this) {
        is Started.Playing -> session
        is Started.Refused -> error("No run started: ${issues.joinToString()}")
    }

/** A run of [adventure] from the shelf, started from [seed] with the options [settings] chose. */
internal fun aRunOf(
    adventure: PluginId,
    seed: String,
    settings: Map<SystemSetting.Id, Option.Id> = emptyMap(),
): Session = StartRun(theShelf(), FixedSeeds(seed))(adventure, settings).session

/** This session carried on by answering with each of [options] in turn. */
internal fun Session.answering(vararg options: String): Session = options.fold(this) { session, option ->
    when (val answered = AnswerDecision(session, Option.Id(option))) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("The answer $option was refused: ${answered.reason.said}")
    }
}
