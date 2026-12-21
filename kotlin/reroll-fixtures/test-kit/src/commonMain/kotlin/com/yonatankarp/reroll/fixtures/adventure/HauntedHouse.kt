package com.yonatankarp.reroll.fixtures.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Bounds
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Clue
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Variant

private fun secret(id: String, truth: String, vararg clues: Pair<String, String>) =
    Secret(Secret.Id(slug(id)), clues.map { (scene, text) -> Clue(sceneId(scene), text) }, truth = truth)

private val DREAD = Clock.Id(slug("rising-dread"))

/**
 * The house on Mere Lane, as the d6 fixture packs ship it. The ghost is mournful or, twice as likely, furious. From
 * the hallway the party tries the cellar door, which raises the house's dread, or talks the caretaker round and learns
 * of her letter on the way. At the door they force the lock: a hit gets them out onto the lane, a mixed one too though
 * the dread rises, and a miss seals the doors. Dread at three seals them as well. Once the dread has risen and the
 * player has luck, the story may cut to footsteps above.
 */
val hauntedHouse: Adventure<Nothing, HasLuck, D6Check, Nothing> = when (
    val result = Adventure.of<Nothing, HasLuck, D6Check, Nothing>(
        D6System.definition.outcomes, sceneId("hallway"), emptyMap(),
        listOf(
            Scene(
                sceneId("hallway"), "The hallway smells of cold ash and old roses.", emptyList(),
                listOf(
                    Choice.Direct(
                        null, "Try the cellar door", null, effects(advance("rising-dread", 1), goto("cellar-door")),
                    ),
                    Choice.Direct(
                        null,
                        "Talk to the caretaker",
                        Condition.Attitude(Npc.Id(slug("caretaker")), Bounds.AtLeast(-1)),
                        effects(adjustAttitude("caretaker", 1), reveal("buried-letter"), goto("cellar-door")),
                    ),
                ),
            ),
            Scene(
                sceneId("cellar-door"), "The door is warm to the touch, and something knocks back.", emptyList(),
                listOf(
                    Choice.Check(
                        null, "Force the lock", null, D6Check(Risk.High),
                        mapOf(
                            Outcomes.Name("hit") to effects(goto("escape")),
                            Outcomes.Name("mixed") to effects(advance("rising-dread", 1), goto("escape")),
                            Outcomes.Name("miss") to effects(goto("doors-seal")),
                        ),
                    ),
                ),
            ),
            Scene(
                sceneId("footsteps-above"), "Slow footsteps cross the floor above, though the house has no upstairs.",
                emptyList(), listOf(Choice.Direct(null, "Keep moving", null, effects(goto("cellar-door")))),
            ),
            Scene(sceneId("doors-seal"), "Every door in the house clicks shut at once.", emptyList(), emptyList()),
            Scene(
                sceneId("escape"), "Cold air and starlight hit you as you stumble out onto Mere Lane.", emptyList(),
                emptyList(),
            ),
        ),
        listOf(
            Npc(
                Npc.Id(slug("caretaker")), -1, listOf(Secret.Id(slug("buried-letter"))),
                requireNotNull(ContentId.parse("d6-base:foe/ghost")),
                name = "Mrs. Hale", pronouns = "she/her", motive = "Keep the cellar locked until the winter is over.",
            ),
        ),
        listOf(
            Faction(
                Faction.Id(slug("the-house")),
                listOf(Clock(DREAD, 3, listOf(Clock.Threshold(3, effects(goto("doors-seal")))), label = "Rising dread")),
                name = "The House", goal = "Keep whoever enters from ever leaving.",
            ),
        ),
        listOf(
            secret(
                "buried-letter",
                "The caretaker sealed the cellar to protect the town.",
                "hallway" to "Fresh mortar dust on the caretaker's sleeves.",
                "cellar-door" to "The lock was fitted from the outside.",
            ),
            secret(
                "what-knocks",
                "The thing behind the cellar door is the caretaker's drowned brother.",
                "cellar-door" to "The knocking follows the rhythm of an old sailors' song.",
                "footsteps-above" to "Wet footprints that stop at the cellar door.",
            ),
        ),
        listOf(
            Variant(
                Variant.Id(slug("ghost-mood")),
                listOf(
                    Variant.Option(1, effects(setFlag("ghost-mournful"))),
                    Variant.Option(2, effects(setFlag("ghost-furious"))),
                ),
            ),
        ),
        listOf(
            Beat(
                Beat.Id(slug("footsteps")), sceneId("footsteps-above"),
                Condition.AllOf(listOf(Condition.Clock(DREAD, Bounds.AtLeast(1)), Condition.System(HasLuck(1)))), 1,
            ),
        ),
        emptyList(),
        Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The haunted house does not hold together: ${result.findings}")
}
