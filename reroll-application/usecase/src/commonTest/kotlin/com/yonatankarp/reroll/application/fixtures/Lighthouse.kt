package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Variant

private fun visited(scene: String, atLeast: Int) = Condition.Visited(sceneId(scene), atLeast)

/**
 * The lighthouse on the rocks, under d6, with a can of oil. The weather is calm or, as likely, a fog bank the party
 * is lost in before they come to the shore; the fog reads thinner once they have been on the shore. From the shore
 * they climb the stairs, taking up more oil, or row back to the harbour, where the fishermen cheer them in if they
 * have luck to spare. The shore reads
 * otherwise once they come back to it, and the stairs once they climb them again. At the top they light the lamp, an
 * easy check: anything but a miss lights it; a miss leaves them at the lamp room's door, which only a key they never
 * find would open.
 */
internal val lighthouse: Adventure<Nothing, HasLuck, D6Check, Nothing> = lighthouseCharted(emptyList())

/** The lighthouse with [pins] on its map. */
internal fun lighthouseCharted(pins: List<Adventure.Pin>): Adventure<Nothing, HasLuck, D6Check, Nothing> = when (
    val result = Adventure.of<Nothing, HasLuck, D6Check, Nothing>(
        D6System.definition.outcomes, sceneId("shore"), mapOf(resource("oil") to 1),
        listOf(
            Scene(
                sceneId("shore"), "Waves break on the rocks below the lighthouse.",
                listOf(Scene.TextVariant(visited("shore", 2), "The tide has risen since you were last on the shore.")),
                listOf(
                    Choice.Direct(null, "Climb the stairs", null, effects(adjust("oil", 1), goto("stairs"))),
                    Choice.Direct(null, "Row back to the harbour", null, effects(setFlag("rowed"), goto("harbour"))),
                ),
            ),
            Scene(
                sceneId("fog-bank"), "Fog swallows the lighthouse.",
                listOf(Scene.TextVariant(visited("shore", 1), "The fog thins over the shore.")),
                listOf(Choice.Direct(null, "Wait it out", null, effects(goto("shore")))),
            ),
            Scene(
                sceneId("stairs"), "The iron stairs wind up into the dark.",
                listOf(Scene.TextVariant(visited("stairs", 2), "The stairs again, and your legs ache.")),
                listOf(
                    Choice.Direct(null, "Go back down", null, effects(goto("shore"))),
                    Choice.Check(
                        null, "Light the lamp", null, D6Check(Risk.Low),
                        mapOf(
                            Outcomes.Name("notMiss") to effects(goto("lamp-lit")),
                            Outcomes.Name("miss") to effects(goto("lamp-room")),
                        ),
                    ),
                ),
            ),
            Scene(
                sceneId("lamp-room"), "The lamp room door is locked.", emptyList(),
                listOf(
                    Choice.Direct(null, "Unlock the door", Condition.Flag(flag("key"), true), effects(goto("lamp-lit"))),
                ),
            ),
            Scene(sceneId("lamp-lit"), "The lamp blazes out over the sea.", emptyList(), emptyList()),
            Scene(
                sceneId("harbour"), "You tie up in the quiet harbour.",
                listOf(
                    Scene.TextVariant(
                        Condition.System(HasLuck(2)), "You tie up in the harbour, and the fishermen cheer you in.",
                    ),
                ),
                emptyList(),
            ),
        ),
        emptyList(), emptyList(), emptyList(),
        listOf(
            Variant(
                Variant.Id(slug("weather")),
                listOf(Variant.Option(1, effects(setFlag("calm"))), Variant.Option(1, effects(goto("fog-bank")))),
            ),
        ),
        emptyList(), emptyList(), Party(), pins,
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The lighthouse does not hold together: ${result.findings}")
}
