package com.yonatankarp.reroll.fixtures.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Scene

const val CREAKING_PORCH = "The porch creaks under you."
const val DARK_CELLAR = "The cellar is dark."

/**
 * A house that says little. Its porch has no text on the first visit and creaks on any after; its cellar is dark on the
 * first visit and has no text on any after; and the garden it ends in has neither text nor choices. The party may wait
 * in the porch and the cellar, which goes back into them, or go on.
 */
val quietHouse: Adventure<Nothing, HasLuck, D6Check, Nothing> = when (
    val result = Adventure.of<Nothing, HasLuck, D6Check, Nothing>(
        D6System.definition.outcomes, sceneId("porch"), emptyMap(),
        listOf(
            Scene(
                sceneId("porch"), "",
                listOf(Scene.TextVariant(Condition.Visited(sceneId("porch"), 2), CREAKING_PORCH)),
                listOf(
                    Choice.Direct(null, "Wait", null, effects(goto("porch"))),
                    Choice.Direct(null, "Go in", null, effects(goto("cellar"))),
                ),
            ),
            Scene(
                sceneId("cellar"), DARK_CELLAR,
                listOf(Scene.TextVariant(Condition.Visited(sceneId("cellar"), 2), "")),
                listOf(
                    Choice.Direct(null, "Wait", null, effects(goto("cellar"))),
                    Choice.Direct(null, "Leave", null, effects(goto("garden"))),
                ),
            ),
            Scene(sceneId("garden"), "", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The quiet house does not hold together: ${result.findings}")
}
