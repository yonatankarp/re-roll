package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryState

/** The d6 fixture packs' goblin. */
internal val GOBLIN = requireNotNull(ContentId.parse("d6-base:foe/goblin"))

private typealias CasinoChoice = Choice<GainLuck, HasLuck, D6Check>

private fun choice(
    id: String?,
    label: String,
    vararg effects: StoryEffect<GainLuck>,
    condition: Condition<HasLuck>? = null,
): CasinoChoice = Choice.Direct(id?.let { Choice.Id.parse(it) }, label, condition, effects(*effects))

private fun scene(id: String, text: String, vararg choices: CasinoChoice) =
    Scene(sceneId(id), text, emptyList(), choices.toList())

/**
 * The casino. On the floor: two bets, a roll for the house, a brawl, and a back room for whoever has two marks. The
 * bar leads back to the floor, out to the street, where the casino ends, or into the vault, whose safe only three
 * marks crack. The pit boss's beat cuts to the office once a roll for the house is lost.
 */
internal val casino: Adventure<GainLuck, HasLuck, D6Check, D6Encounter> = when (
    val result = Adventure.of(
        D6System.definition.outcomes, sceneId("floor"), emptyMap(),
        listOf(
            scene(
                "floor", "The gaming floor.",
                choice("bet", "Place two bets", gainLuck(1), gainLuck(2), goto("bar")),
                Choice.Check(
                    Choice.Id.parse("dice"), "Roll for the house", null, D6Check(Risk.Low),
                    mapOf(
                        Outcomes.Name("notMiss") to effects(setFlag("won"), goto("bar")),
                        Outcomes.Name("miss") to effects(setFlag("lost"), goto("bar")),
                    ),
                ),
                choice("brawl", "Start a brawl", startEncounter("brawl"), setFlag("brawled"), goto("bar")),
                choice("vip", "Into the back room", goto("street"), condition = Condition.System(HasLuck(2))),
            ),
            scene(
                "bar", "The bar.",
                choice(null, "Back to the floor", goto("floor")), choice(null, "Leave", goto("street")),
                choice(null, "Into the vault", goto("vault")),
            ),
            scene(
                "vault", "The vault.",
                choice(null, "Crack the safe", goto("street"), condition = Condition.System(HasLuck(3))),
            ),
            scene("office", "The pit boss's office.", choice(null, "Apologise", goto("street"))),
            scene("street", "The street outside."),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(),
        listOf(Beat(Beat.Id(slug("pit-boss")), sceneId("office"), Condition.Flag(FlagId(slug("lost")), true), 1)),
        listOf(EncounterOutcomes(D6Encounter(Encounter.Id("brawl"), listOf(GOBLIN)), null, null, null)),
        Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The casino does not hold together: ${result.findings}")
}

/** The casino's story standing in [scene], entered there. */
internal fun inTheCasino(scene: String) = casino.begin().apply(entered(scene))

/**
 * A run of the casino opened from the seed chips, its play dice untouched, waiting on [stack] with the story at
 * [story] and the croupier's [tally]. Each part can be put otherwise.
 */
internal fun aRunInTheCasino(
    stack: List<Stacked<CroupierFrame, Raise, GainLuck>> = emptyList(),
    story: StoryState = inTheCasino("floor"),
    tally: Tally = Tally(0),
) = GameState(RngState.fromSeed("chips:play"), stack, story, tally)
