package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Scene

/**
 * The gatehouse, under d6: at the gate the party walks on to the inner door, which only a key they never find
 * opens, so the story comes to a dead end there; or they turn home, where it ends; or they face the gatekeeper, a
 * lone goblin, and go home once it is beaten.
 */
internal val gatehouse: Adventure<GainLuck, HasLuck, D6Check, D6Encounter> = when (
    val result = Adventure.of<GainLuck, HasLuck, D6Check, D6Encounter>(
        D6System.definition.outcomes, sceneId("gate"), emptyMap(),
        listOf(
            Scene(
                sceneId("gate"), "The gate stands open.", emptyList(),
                listOf(
                    Choice.Direct(null, "Walk on", null, effects(goto("inner-door"))),
                    Choice.Direct(null, "Turn home", null, effects(goto("home"))),
                    Choice.Direct(null, "Face the gatekeeper", null, effects(startEncounter("gatekeeper"), goto("home"))),
                ),
            ),
            Scene(
                sceneId("inner-door"), "The inner door is locked.", emptyList(),
                listOf(Choice.Direct(null, "Unlock it", Condition.Flag(FlagId(slug("key")), true), effects(goto("home")))),
            ),
            Scene(sceneId("home"), "You are home.", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
        listOf(EncounterOutcomes(D6Encounter(Encounter.Id("gatekeeper"), listOf(GOBLIN)), null, null, null)),
        Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The gatehouse does not hold together: ${result.findings}")
}
