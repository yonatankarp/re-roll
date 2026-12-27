package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.dice.Rolls
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.opening
import com.yonatankarp.reroll.story.party.Companion
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

private fun slug(text: String) = requireNotNull(Slug.parse(text))

// A run starts where its adventure's files say: each variant rolled by the weights written, a weight not written
// being 1, the party of the size and the companions written, and each NPC at the attitude written.
class OpeningTest {
    @Test
    fun `the haunted house rolls the ghosts mood by the weights its file gives`() {
        // Given
        val catalog = scanPlugins(Folders(repository), listOf("kotlin/testing/d6"))
        val selected = Selection.of(catalog.installed, PluginId.of("haunted-house"), listOf(D6System.definition))
        val house = when (selected) {
            is Selection.Refused -> error("Refused: ${selected.findings}")
            is Selection.Selected -> when (val content = readContent(Folders(repository), catalog, selected, D6Entries(), D6Story())) {
                is Content.Read -> content.adventures.getValue(PluginId.of("haunted-house"))
                is Content.Refused -> error("Refused: ${content.issues}")
            }
        }
        fun mood(flag: String) = StoryFrame.ApplyEffects(Effects(listOf(StoryEffect.SetFlag(FlagId(slug(flag)), true))))
        val start = StoryFrame.EnterScene(Scene.Id(slug("hallway")))
        val expected = listOf<Pair<List<StoryFrame<*>>, List<Int>>>(
            listOf(mood("ghost-mournful"), start) to listOf(3),
            listOf(mood("ghost-furious"), start) to listOf(3),
            listOf(mood("ghost-furious"), start) to listOf(3),
        )

        // When
        val actual = listOf(0, 1, 2).map { roll -> Rolls(roll).let { dice -> house.opening(dice) to dice.asked } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party is of the size and the companions its adventure says`() {
        // Given
        val storage = anAdventureWith(
            "adventure.yaml",
            "title: T\nstartScene: start\nparty: { size: 3, companions: [{ name: Ada, pronouns: she/her }, " +
                "{ name: Bo, pronouns: he/him }, { name: Cy, pronouns: they/them }] }\n",
        )
        val dice = Rolls(0)
        val expected = mapOf(
            ActorId("companion-1") to Companion("Ada", "she/her"),
            ActorId("companion-2") to Companion("Bo", "he/him"),
        ) to listOf(3, 2)

        // When
        val party = when (val content = storage.read()) {
            is Content.Read -> content.adventures.getValue(PluginId.of("a")).party
            is Content.Refused -> error("Refused: ${content.issues}")
        }
        val actual = party.companions(dice) to dice.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an NPC starts at the attitude written or at nothing`() {
        // Given
        val storage = anAdventureWith(
            "npcs.yaml",
            "- { id: n, name: N, pronouns: p, motive: m }\n- { id: m, name: M, pronouns: p, motive: m, attitude: -2 }\n",
        )
        val expected = listOf(0, -2)

        // When
        val story = when (val content = storage.read()) {
            is Content.Read -> content.adventures.getValue(PluginId.of("a")).begin()
            is Content.Refused -> error("Refused: ${content.issues}")
        }
        val actual = listOf("n", "m").map { story.attitude(Npc.Id(slug(it))) }

        // Then
        assertEquals(expected, actual)
    }
}
