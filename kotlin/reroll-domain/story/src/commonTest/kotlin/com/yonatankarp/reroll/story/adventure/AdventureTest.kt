package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.story.fixtures.D6
import com.yonatankarp.reroll.story.fixtures.NO_ENCOUNTERS
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.attitude
import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.built
import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clockAt
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounter
import com.yonatankarp.reroll.story.fixtures.faction
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.flagIs
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.hallWith
import com.yonatankarp.reroll.story.fixtures.npc
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.resourceAt
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secret
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.start
import com.yonatankarp.reroll.story.fixtures.system
import com.yonatankarp.reroll.story.fixtures.variantId
import com.yonatankarp.reroll.story.fixtures.visited
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Bounds
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Variant
import kotlin.test.Test
import kotlin.test.assertEquals

// The adventures that are built, and the one thing that cannot be built at all.
class AdventureTest {
    // A resource starts at 0 or more.
    @Test
    fun `no resource starts below nothing`() {
        // Given
        val expected = mapOf(
            mapOf("gold" to -1) to "Resource gold can't start at -1",
            mapOf("gold" to 0) to null,
            mapOf("gold" to 1) to null,
            mapOf("gold" to -2, "food" to 1, "oil" to 1) to "Resource gold can't start at -2",
            mapOf("gold" to 1, "food" to -3, "oil" to 1) to "Resource food can't start at -3",
            mapOf("gold" to 1, "food" to 1, "oil" to -4) to "Resource oil can't start at -4",
        )

        // When
        val actual = expected.keys.associateWith { resources -> refusal { adventure(resources = resources) } }

        // Then
        assertEquals(expected, actual)
    }

    // The first, middle and last of each kind, one of
    // them a resource that starts at 0.
    @Test
    fun `an adventure that names only what it declares is built`() {
        // Given
        val everyEffect = listOf("hall", "attic", "cellar").map(::goto) +
            listOf("dread", "tide", "dusk").map(::advance) +
            listOf("hale", "finch", "crow").map(::adjustAttitude) +
            listOf("gold", "food", "oil").map(::adjustResource) +
            listOf("rats", "ghost", "mob").map(::start) +
            listOf("letter", "knock", "well").map(::reveal)
        val everyLeaf = listOf("hall", "attic", "cellar").map { visited(it) } +
            listOf("dread", "tide", "dusk").map { clockAt(it) } +
            listOf("hale", "finch", "crow").map { attitude(it) } +
            listOf("gold", "food", "oil").map { resourceAt(it) } +
            flagIs("lit")
        val namingEverything = hallWith(
            choice(*everyEffect.toTypedArray()),
            choice(goto("attic"), condition = Condition.AllOf(everyLeaf)),
        )
        val namingNothing = hallWith()
        val expected = listOf(null, null)

        // When
        val actual = listOf(namingEverything, namingNothing).map { findings(adventure(scenes = it)) }

        // Then
        assertEquals(expected, actual)
    }

    // The two sample adventures, goblin-ambush and haunted-house, with the d6 system's own effect and predicate
    // where they use them.
    @Test
    fun `each fixture adventure is built`() {
        // Given
        val goblinAmbush = {
            Adventure.of(
                D6, sceneId("road"), emptyMap(),
                listOf(
                    scene(
                        "road",
                        check(
                            "notMiss" to effects(setFlag("spotted-ambush"), goto("fight")),
                            "miss" to effects(start("roadside"), goto("fight")),
                        ),
                        choice(goto("village")),
                    ),
                    Scene(
                        sceneId("fight"), "A room", emptyList(),
                        listOf(choice(system(GainLuck(1)), goto("safe-road"))),
                    ),
                    scene("village"),
                    scene("safe-road"),
                ),
                listOf(npc("elder", "goblin-pact")), emptyList(), listOf(secret("goblin-pact", "road", "village")),
                emptyList(), emptyList<Beat<Nothing>>(), listOf(encounter("roadside")),
                Party(),
            )
        }
        val dread = Clock(clockId("rising-dread"), 3, listOf(Clock.Threshold(3, effects(goto("doors-seal")))), label = "A count")
        val ghostMood = Variant(
            variantId("ghost-mood"),
            listOf(
                Variant.Option(1, effects(setFlag("ghost-mournful"))),
                Variant.Option(2, effects(setFlag("ghost-furious"))),
            ),
        )
        val footsteps = Beat(
            beatId("footsteps"), sceneId("footsteps-above"),
            Condition.AllOf(listOf(clockAt("rising-dread"), Condition.System(HasLuck(1)))), 1,
        )
        val hauntedHouse = {
            Adventure.of(
                D6, sceneId("hallway"), emptyMap(),
                listOf(
                    scene(
                        "hallway",
                        choice(advance("rising-dread"), goto("cellar-door")),
                        choice(
                            adjustAttitude("caretaker"), reveal("buried-letter"), goto("cellar-door"),
                            condition = attitude("caretaker", Bounds.AtLeast(-1)),
                        ),
                    ),
                    scene(
                        "cellar-door",
                        check(
                            "hit" to effects(goto("escape")),
                            "mixed" to effects(advance("rising-dread"), goto("escape")),
                            "miss" to effects(goto("doors-seal")),
                        ),
                    ),
                    scene("footsteps-above", choice(goto("cellar-door"))),
                    scene("doors-seal"),
                    scene("escape"),
                ),
                listOf(Npc(npcId("caretaker"), -1, listOf(secretId("buried-letter")), null, name = "Someone", pronouns = "they/them", motive = "To get by.")),
                listOf(faction("the-house", dread)),
                listOf(
                    secret("buried-letter", "hallway", "cellar-door"),
                    secret("what-knocks", "cellar-door", "footsteps-above"),
                ),
                listOf(ghostMood), listOf(footsteps), NO_ENCOUNTERS,
                Party(),
            )
        }
        val expected = listOf(null, null)

        // When
        val actual = listOf(findings(goblinAmbush()), findings(hauntedHouse()))

        // Then
        assertEquals(expected, actual)
    }
}
