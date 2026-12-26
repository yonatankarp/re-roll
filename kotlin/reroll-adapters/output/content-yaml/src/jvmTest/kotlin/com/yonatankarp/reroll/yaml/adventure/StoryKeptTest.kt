package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.content.issues
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import kotlin.test.Test
import kotlin.test.assertEquals

private const val CLUES = "clues: [{ scene: start, text: A }, { scene: start, text: B }]"

private object Unused : Encounter {
    override val id = Encounter.Id("unused")
    override val references: List<ContentId> get() = emptyList()
}

// The parts of a story that no rule reads are kept as written, and are required as the rest are.
class StoryKeptTest {
    private fun drafted(file: StoryFile, text: String): StoryDrafts<Unused> {
        val document = YamlDocument.of(text) as YamlDocument.Read
        val documents = mapOf<StoryFile, Yaml?>(file to document.yaml)
        return StoryDrafts.of(documents) { Decoded.Read(Unused) }
    }

    @Test
    fun `an NPC keeps its name pronouns and motive beside what the rules read`() {
        // Given
        val text = "- { id: guide, name: ' Ada ', pronouns: She/Her, motive: 'Go, now!', attitude: 2, " +
            "knows: [well], statsId: 'd6:foe/ghost' }\n"
        val expected = listOf(" Ada ", "She/Her", "Go, now!", "2", "[well]", "d6:foe/ghost")

        // When
        val actual = drafted(StoryFile.Npcs, text).npcs.single().npc.let {
            listOf(it.name, it.pronouns, it.motive, "${it.attitude}", "${it.knows}", "${it.statsId}")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a secret keeps its truth and its spoiler terms in order`() {
        // Given
        val text = "- { id: well, truth: 'It is Dry.', spoilerTerms: [zinc, Alum], $CLUES }\n" +
            "- { id: door, truth: T, $CLUES }\n"
        val expected = listOf("It is Dry." to listOf("zinc", "Alum"), "T" to emptyList())

        // When
        val actual = drafted(StoryFile.Secrets, text).secrets.map { it.truth to it.spoilerTerms }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a faction keeps its name and goal and a clock its label`() {
        // Given
        val text = "- { id: sea, name: The Sea, goal: 'Rise.', clocks: [{ id: tide, label: High tide, max: 3 }] }\n"
        val expected = listOf("The Sea", "Rise.", "High tide", "3")

        // When
        val actual = drafted(StoryFile.Factions, text).factions.single().let {
            val clock = it.clocks.single()
            listOf(it.name, it.goal, clock.label, "${clock.max}")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missing or empty part of an NPC is told with its id`() {
        // Given
        val storage = anAdventureWith(
            "npcs.yaml",
            "- { id: guide, name: N, motive: '' }\n- { id: cook, name: 1, pronouns: p, motive: m }\n",
        )
        val expected = inAdventure(
            "npcs.yaml",
            "guide: 0.pronouns: missing, expected text",
            "guide: 0.motive: must be at least 1 character long",
            "cook: 1.name: expected text, found a number",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missing truth or an empty spoiler term is told with the secrets id`() {
        // Given
        val storage = anAdventureWith(
            "secrets.yaml",
            "- { id: well, spoilerTerms: [''], $CLUES }\n",
        )
        val expected = inAdventure(
            "secrets.yaml",
            "well: 0.truth: missing, expected text",
            "well: 0.spoilerTerms.0: must be at least 1 character long",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missing part of a faction or clock is told with its id`() {
        // Given
        val storage = anAdventureWith(
            "factions.yaml",
            "- { id: sea, clocks: [{ id: tide, max: 3 }] }\n",
        )
        val expected = inAdventure(
            "factions.yaml",
            "sea: 0.name: missing, expected text",
            "sea: 0.goal: missing, expected text",
            "sea/tide: 0.clocks.0.label: missing, expected text",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
