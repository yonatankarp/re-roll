package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.StoryState

/**
 * The arena: at the start the party may fight, and then goes on to the end, where the adventure ends. What the
 * adventure plans for a defeat in the fight is [onDefeat], nothing unless given; the [party] is the player alone
 * unless given.
 */
internal fun anArena(
    onDefeat: Effects<GainLuck>? = null,
    party: Party = Party(1),
): Adventure<GainLuck, HasLuck, D6Check, D6Encounter> = when (
    val result = Adventure.of<GainLuck, HasLuck, D6Check, D6Encounter>(
        D6System.definition.outcomes, sceneId("start"), emptyMap(),
        listOf(
            Scene(
                sceneId("start"), "Start.", emptyList(),
                listOf(Choice.Direct(null, "Fight", null, effects(startEncounter("fight"), goto("end")))),
            ),
            Scene(sceneId("end"), "End.", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
        listOf(EncounterOutcomes(D6Encounter(Encounter.Id("fight"), listOf(GOBLIN)), null, onDefeat, null)),
        party,
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The arena does not hold together: ${result.findings}")
}

/** The arena played under [skirmish]. */
internal fun anArenaFight(skirmish: Skirmish = Skirmish(), onDefeat: Effects<GainLuck>? = null) =
    Game(skirmish, anArena(onDefeat))

/** The arena played under [skirmish] by the player and one companion, who fights beside the player. */
internal fun anArenaFightWithACompanion(skirmish: Skirmish = Skirmish()) = Game(skirmish, anArena(party = Party(2)))

/**
 * A run of the arena at its start, its play dice untouched from the seed arena, waiting on [stack] with the fight at
 * [bout]. Each part can be put otherwise.
 */
internal fun aRunInTheArena(
    stack: List<Stacked<Move, Cue, GainLuck>> = emptyList(),
    bout: Bout = Bout(emptyList(), 0, 0, 0, 0),
    story: StoryState = anArena().begin().apply(entered("start")),
) = GameState(RngState.fromSeed("arena:play"), stack, story, bout)
