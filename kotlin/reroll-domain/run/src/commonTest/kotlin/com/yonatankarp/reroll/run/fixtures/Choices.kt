package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.SystemRules
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.frame.StoryDecision
import com.yonatankarp.reroll.story.frame.offer
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Scene

/**
 * What a run waits on to make the choice of [scene] the player answered with [answer]: the frame the scene's own
 * decision gives for it, since only a scene's decision makes one. The choice is named by its id, or by its place
 * when [answer] is a number.
 */
internal fun resolveChoice(scene: String, answer: String): Stacked.Story<GainLuck> {
    val choices = answer.toIntOrNull()?.let { place -> List(place + 1) { aChoice(null) } } ?: listOf(aChoice(answer))
    val adventure = when (
        val built = Adventure.of<GainLuck, HasLuck, D6Check, D6Encounter>(
            D6System.definition.outcomes, sceneId(scene), emptyMap(),
            listOf(
                Scene(sceneId(scene), scene, emptyList(), choices),
                Scene(sceneId(THE_END), "The end.", emptyList(), emptyList()),
            ),
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), Party(),
        )
    ) {
        is AdventureResult.Built -> built.adventure
        is AdventureResult.Refused -> error("A scene of one choice does not hold together: ${built.findings}")
    }
    val rules = SystemRules(Croupier(), Tally(0), SeededDice(RngState.fromSeed(scene)))
    return when (val offered = adventure.offer(adventure.begin().apply(entered(scene)), rules)) {
        is StoryDecision.Asked -> Stacked.Story(offered.decision.answered(Option.Id(answer)))
        StoryDecision.Ending, StoryDecision.DeadEnd -> error("Scene $scene offers nothing")
    }
}

private fun aChoice(id: String?) =
    Choice.Direct<GainLuck, HasLuck>(id?.let { Choice.Id.parse(it) }, "Choose", null, effects(goto(THE_END)))

// Where every choice of the scene leads, so the adventure has an end.
private const val THE_END = "the-end-of-the-choice"
