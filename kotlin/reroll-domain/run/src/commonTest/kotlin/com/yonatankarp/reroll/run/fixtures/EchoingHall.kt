package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Scene

internal const val EMPTY_HALL = "The hall is long and empty."
internal const val ECHOING_HALL = "Your footsteps echo down the hall."
internal const val OUTSIDE = "You step outside."

/**
 * A hall the party may wait in or leave. It reads as empty on the first visit and echoing on any after. Waiting marks
 * that the party waited and goes back into the hall, and once the party has waited the story may cut to the hall
 * again, so one wait can enter the hall twice.
 */
internal val echoingHall: Adventure<Nothing, HasLuck, D6Check, Nothing> = when (
    val result = Adventure.of<Nothing, HasLuck, D6Check, Nothing>(
        D6System.definition.outcomes, sceneId("hall"), emptyMap(),
        listOf(
            Scene(
                sceneId("hall"), EMPTY_HALL,
                listOf(Scene.TextVariant(Condition.Visited(sceneId("hall"), 2), ECHOING_HALL)),
                listOf(
                    Choice.Direct(null, "Wait", null, effects(setFlag("waited"), goto("hall"))),
                    Choice.Direct(null, "Leave", null, effects(goto("out"))),
                ),
            ),
            Scene(sceneId("out"), OUTSIDE, emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(),
        listOf(Beat(Beat.Id(slug("echo")), sceneId("hall"), Condition.Flag(FlagId(slug("waited")), true), 1)),
        emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The echoing hall does not hold together: ${result.findings}")
}
