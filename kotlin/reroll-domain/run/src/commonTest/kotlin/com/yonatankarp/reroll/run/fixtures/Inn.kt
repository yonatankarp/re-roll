package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect

private fun choice(id: String, vararg effects: StoryEffect<GainLuck>, condition: Condition<HasLuck>? = null) =
    Choice.Direct(Choice.Id.parse(id), id, condition, Effects<GainLuck>(effects.toList()))

/**
 * The inn. Its hall leaves time to rest: the party can linger there, which stays in the hall, go up to the attic, or
 * down to the cellar, or leave for the street, where the story ends. The attic is too cramped to rest in, and leads
 * back down to the hall. The cellar's only way out opens to nobody, so it is a dead end.
 */
internal val inn: Adventure<GainLuck, HasLuck, D6Check, D6Encounter> = when (
    val result = Adventure.of<GainLuck, HasLuck, D6Check, D6Encounter>(
        D6System.definition.outcomes, sceneId("hall"), emptyMap(),
        listOf(
            Scene(
                sceneId("hall"), "The hall.", emptyList(),
                listOf(
                    choice("linger", setFlag("lingered")), choice("up", goto("attic")), choice("down", goto("cellar")),
                    choice("leave", goto("street")),
                ),
            ),
            Scene(sceneId("attic"), "The attic.", emptyList(), listOf(choice("back", goto("hall"))), rest = false),
            Scene(
                sceneId("cellar"), "The cellar.", emptyList(),
                listOf(choice("climb", goto("hall"), condition = Condition.System(HasLuck(9)))),
            ),
            Scene(sceneId("street"), "The street.", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The inn does not hold together: ${result.findings}")
}

/** A nap the croupier lets the party take between a scene's choices, which gains a point of luck. */
internal val NAP = RestOption(Option(Option.Id("nap"), "Nap"), GainLuck(1), "Gain a point of luck")

/** Polishing boots, which a croupier lets the player do between a scene's choices for two points of luck. */
internal val POLISH = SceneAction(Option(Option.Id("polish:boots"), "Polish your boots"), GainLuck(2))

/** Praying at the shrine, for three points of luck, which takes a rest's time. */
internal val PRAY = SceneAction(Option(Option.Id("pray:shrine"), "Pray at the shrine"), GainLuck(3), needsRest = true)
