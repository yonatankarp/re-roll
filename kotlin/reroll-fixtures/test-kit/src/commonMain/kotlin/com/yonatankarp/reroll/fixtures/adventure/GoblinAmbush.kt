package com.yonatankarp.reroll.fixtures.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clue
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret

/** The goblin of the d6 base pack. */
private val GOBLIN = requireNotNull(ContentId.parse("d6-base:foe/goblin"))

/** The goblin chief, the ambush's own foe. */
val CHIEF = requireNotNull(ContentId.parse("goblin-ambush:foe/chief"))

/**
 * The ambush on the old road, as the d6 fixture packs ship it. On the road the party checks the treeline, and on a
 * miss the goblins rush them before they come to the fight; or they turn back to the village, where it ends. In the
 * fight they drive the goblins off, gaining luck, and come to the safe road, where it ends too.
 */
val goblinAmbush: Adventure<GainLuck, Nothing, D6Check, D6Encounter> = when (
    val result = Adventure.of<GainLuck, Nothing, D6Check, D6Encounter>(
        D6System.definition.outcomes, sceneId("road"), emptyMap(),
        listOf(
            Scene(
                sceneId("road"), "Two dead horses block the trail, and the crows have not touched them.", emptyList(),
                listOf(
                    Choice.Check(
                        null, "Check the treeline", null, D6Check(Risk.Low),
                        mapOf(
                            Outcomes.Name("notMiss") to effects(setFlag("spotted-ambush"), goto("fight")),
                            Outcomes.Name("miss") to effects(startEncounter("roadside"), goto("fight")),
                        ),
                    ),
                    Choice.Direct(null, "Turn back and warn the village", null, effects(goto("village"))),
                ),
            ),
            Scene(
                sceneId("fight"), "Arrows hiss out of the pines as the goblins rush the road.", emptyList(),
                listOf(Choice.Direct(null, "Drive them off", null, effects(gainLuck(1), goto("safe-road")))),
            ),
            Scene(
                sceneId("village"),
                "The elder listens, then asks who will walk the road next.",
                emptyList(),
                emptyList(),
            ),
            Scene(sceneId("safe-road"), "The road is quiet again, for now.", emptyList(), emptyList()),
        ),
        listOf(Npc(Npc.Id(slug("elder")), 0, listOf(Secret.Id(slug("goblin-pact"))), null, name = "Elder Maren", pronouns = "she/her", motive = "Keep the road closed so that no outsider sees what the village is hiding.")),
        emptyList(),
        listOf(
            Secret(
                Secret.Id(slug("goblin-pact")),
                listOf(
                    Clue(sceneId("road"), "The dead horses wear the village's brand."),
                    Clue(sceneId("village"), "The granary is half empty in a good harvest year."),
                ),
                truth = "The elder pays the goblins in grain to keep travelers off the road.",
            ),
        ),
        emptyList(), emptyList(),
        listOf(EncounterOutcomes(D6Encounter(Encounter.Id("roadside"), listOf(GOBLIN, CHIEF)), null, null, null)),
        Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The goblin ambush does not hold together: ${result.findings}")
}
