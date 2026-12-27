package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Scene

/** Tea in the parlour, under the house's rules: its clock races at a swift pace and ticks at any other. */
internal val parlour: Adventure<Nothing, PaceIs, Nothing, Nothing> = when (
    val result = Adventure.of<Nothing, PaceIs, Nothing, Nothing>(
        HouseRules.definition.outcomes, sceneId("parlour"), emptyMap(),
        listOf(
            Scene(
                sceneId("parlour"), "The parlour clock ticks.",
                listOf(Scene.TextVariant(Condition.System(PaceIs(pace("swift"))), "The parlour clock races.")),
                listOf(Choice.Direct(null, "Leave", null, effects(goto("hall")))),
            ),
            Scene(sceneId("hall"), "The hall is quiet.", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The parlour does not hold together: ${result.findings}")
}
