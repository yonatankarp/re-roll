package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.D6
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.NO_ENCOUNTERS
import com.yonatankarp.reroll.story.fixtures.WatchedRules
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.after
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.built
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clue
import com.yonatankarp.reroll.story.fixtures.clueRevealed
import com.yonatankarp.reroll.story.fixtures.d6Encounter
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounter
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordBeats
import com.yonatankarp.reroll.story.fixtures.fordEncounters
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.npcAt
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.resourceId
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secret
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.fixtures.secretRevealed
import com.yonatankarp.reroll.story.fixtures.start
import com.yonatankarp.reroll.story.frame.Offered
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.offer
import com.yonatankarp.reroll.story.frame.offered
import com.yonatankarp.reroll.story.frame.run
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Secret
import kotlin.test.Test
import kotlin.test.assertEquals

// An adventure keeps its own copies of what it was built from.
class AdventureKeepsItsPartsTest {
    // The adventure is checked and kept as its own copies: what the caller does to its collections afterwards
    // reaches neither the NPCs nor the resources the story begins with, nor the clue a secret is revealed by, nor
    // what a scene offers.
    @Test
    fun `keeps its parts when the callers collections change`() {
        // Given
        val npcs = mutableListOf(npcAt("hale", 2), npcAt("finch", -1))
        val resources = mutableMapOf(resourceId("gold") to 4)
        val secrets = mutableListOf(
            Secret(
                secretId("letter"),
                listOf(clue("hall", "Ash in the grate"), clue("attic", "A page under the bed")),
                truth = "What is so.",
            ),
        )
        val scenes = mutableListOf(scene("hall", choice(goto("attic"), label = "Climb")), scene("attic"))
        val adventure = built(
            Adventure.of(
                D6, sceneId("hall"), resources, scenes, npcs, emptyList(), secrets, emptyList(), emptyList(),
                NO_ENCOUNTERS,
                Party(),
            ),
        )
        val expectedOffered = Offered("scene:hall", ActorId.PLAYER, "A room", listOf("0" to "Climb"))
        val expectedAttitudes = listOf(2, -1, 0)
        val expectedResources = listOf(4, 0)
        val expectedRevealed = listOf(secretRevealed("letter"), clueRevealed("letter", "Ash in the grate"))

        // When
        npcs[0] = npcAt("hale", 7)
        npcs.removeLast()
        npcs += npcAt("crow", 3)
        resources[resourceId("gold")] = 9
        resources[resourceId("food")] = 1
        secrets[0] = Secret(secretId("letter"), listOf(clue("hall", "Swapped"), clue("attic", "Swapped too")), truth = "What is so.")
        scenes[0] = scene("hall", choice(goto("attic"), label = "Swapped"), choice(goto("attic")))
        scenes += scene("cellar")
        val story = adventure.begin()
        val actualOffered = offered(adventure.offer(story.after(entered("hall")), d6Rules()))
        val actualRevealed =
            adventure.run(StoryFrame.ApplyEffects(effects(reveal("letter"))), story, d6Rules(), LoadedDice()).events
        val actualAttitudes = listOf("hale", "finch", "crow").map { story.attitude(npcId(it)) }
        val actualResources = listOf("gold", "food").map { story.resource(resourceId(it)) }

        // Then
        assertEquals(expectedOffered, actualOffered)
        assertEquals(expectedAttitudes, actualAttitudes)
        assertEquals(expectedResources, actualResources)
        assertEquals(expectedRevealed, actualRevealed)
    }

    // The ford's beats and encounters, read by the director and by an encounter's start after the caller's lists
    // have changed. With the
    // caller's beats the storm would weigh 5 and the toll would be gone, so the die would be asked below 5 and the
    // storm would fire; with the caller's encounters the mob would have nothing planned.
    @Test
    fun `keeps its beats and encounters when the callers lists change`() {
        // Given
        val beats = fordBeats().toMutableList()
        val encounters = fordEncounters().toMutableList()
        val ford = ford(beats, encounters)
        val onTheBank = ford.begin().after(entered("bank"))
        val expectedFired = listOf(beatFired("toll"))
        val expectedAsked = listOf(3)
        val expectedOptions = listOf(Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = true))

        // When
        beats[0] = Beat(beatId("storm"), sceneId("squall"), null, 5)
        beats.removeAt(1)
        encounters[4] = EncounterOutcomes(d6Encounter("mob"), null, null, null)
        encounters.removeFirst()
        val dice = LoadedDice(2)
        val actualFired = ford.run(StoryFrame.Director, onTheBank, d6Rules(), dice).events
        val actualAsked = dice.asked
        val rules = WatchedRules(d6Rules())
        ford.run(StoryFrame.ApplyEffects(effects(start("mob"))), onTheBank, rules, LoadedDice())
        val actualOptions = rules.started.map { it.second }

        // Then
        assertEquals(expectedFired, actualFired)
        assertEquals(expectedAsked, actualAsked)
        assertEquals(expectedOptions, actualOptions)
    }
}
