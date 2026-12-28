package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FOES = "- { id: a:foe/x, name: X }\n- { id: a:foe/y, name: Y }\n"

// The keeper of the gate, whose stat block is the adventure's own and nobody else's, and two guards sharing one.
private const val NPCS = "- { id: keeper, name: K, pronouns: P, motive: M, statsId: 'a:foe/x', library: ['b/0003-keeper'] }\n" +
    "- { id: guard, name: G, pronouns: P, motive: M, statsId: 'a:foe/y', library: ['b/0004-guard'] }\n" +
    "- { id: other, name: O, pronouns: P, motive: M, statsId: 'a:foe/y', library: ['b/0005-other'] }\n" +
    "- { id: sage, name: S, pronouns: P, motive: M, library: ['b/0006-sage#tower'] }\n"

/** The adventure a whose start leads to its end with [start]'s choices and keys, its NPCs and encounters as above. */
private fun aGateScene(start: String, encounters: String = "- { id: gate, foes: [a:foe/x, a:foe/y], library: ['b/0002-gate#fight'] }\n") =
    anAdventure(
        mapOf(
            "scenes.yaml" to "- id: start\n  text: S\n$start- { id: end, text: E }\n",
            "npcs.yaml" to NPCS,
            "encounters.yaml" to encounters,
            "foes/a.yaml" to FOES,
        ),
    )

// What the start of the adventure a links, as read.
private fun D6Content.start(): SceneLinks<D6Check> = when (this) {
    is Content.Read -> links.getValue(PluginId.of("a")).getValue(Scene.Id(requireNotNull(Slug.parse("start"))))
    is Content.Refused -> error("Refused: $issues")
}

private fun foe(name: String) = requireNotNull(ContentId.parse("a:foe/$name"))

// A scene names the books' sections its DM needs, and so do the NPCs met there and the encounters it starts: they are
// kept as written, in that order, each NPC and encounter once, with what those encounters fight and the checks asked.
class SceneLinksTest {
    @Test
    fun `a scene links its own headings, then each NPC's met there, then each encounter's it starts`() {
        // Given
        val storage = aGateScene(
            "  library: ['b/0001-gate', 'b/0001-gate#door']\n  choices:\n" +
                "    - { label: Fight, effects: [{ kind: startEncounter, encounter: gate }, { kind: adjustAttitude, npc: sage, by: 1 }, $TO_END] }\n",
        )
        val expected = listOf("b/0001-gate", "b/0001-gate#door", "b/0006-sage#tower", "b/0003-keeper", "b/0002-gate#fight")

        // When
        val actual = storage.read().start().written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an NPC is met where a choice's condition, a text's condition or a check's result names its attitude`() {
        // Given
        val storage = aGateScene(
            "  textVariants: [{ when: { kind: attitude, npc: guard, atLeast: 1 }, text: T }]\n  choices:\n" +
                "    - { label: Ask, when: { kind: attitude, npc: sage, atLeast: 1 }, effects: [$TO_END] }\n" +
                "    - { label: Roll, check: { risk: low }, results: { notMiss: [{ kind: adjustAttitude, npc: keeper, by: 1 }, $TO_END], miss: [$TO_END] } }\n",
        )
        val expected = listOf("b/0004-guard", "b/0006-sage#tower", "b/0003-keeper")

        // When
        val actual = storage.read().start().written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter meets the NPC whose own stat block it fights, never those that share one, and each once`() {
        // Given
        val storage = aGateScene(
            "  choices:\n    - { label: Fight, effects: [{ kind: startEncounter, encounter: gate }, { kind: adjustAttitude, npc: keeper, by: 1 }, $TO_END] }\n" +
                "    - { label: Again, effects: [{ kind: startEncounter, encounter: gate }, $TO_END] }\n",
            encounters = "- { id: gate, foes: [a:foe/y, a:foe/x] }\n",
        )
        val expected = listOf("b/0003-keeper")

        // When
        val actual = storage.read().start().written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an NPC a scene says is there links the notes alone of its sections, after all else, and none of its boxes`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "scenes.yaml" to "- { id: start, text: S, present: [sage, guard], library: ['b/0001-gate'], choices: [{ label: Go, effects: [$TO_END] }] }\n" +
                    "- { id: end, text: E }\n",
                "npcs.yaml" to "- { id: sage, name: S, pronouns: P, motive: M, library: ['b/0006-sage#tower', 'b/0006-sage#box=1', 'b/0007-tower#notes'] }\n" +
                    "- { id: guard, name: G, pronouns: P, motive: M, library: ['b/0004-guard'] }\n" +
                    "- { id: other, name: O, pronouns: P, motive: M, library: ['b/0005-other'] }\n",
            ),
        )
        val expected = listOf("b/0001-gate", "b/0006-sage#tower#notes", "b/0007-tower#notes", "b/0004-guard#notes")

        // When
        val actual = storage.read().start().written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a present NPC a choice names too links its sections whole, once`() {
        // Given
        val storage = aGateScene("  present: [sage]\n  choices:\n    - { label: Ask, effects: [{ kind: adjustAttitude, npc: sage, by: 1 }, $TO_END] }\n")
        val expected = listOf("b/0006-sage#tower")

        // When
        val actual = storage.read().start().written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an NPC said to be there that the adventure does not have is told as unknown, like one a choice names`() {
        // Given
        val storage = aGateScene("  present: [sage, ghost]\n  choices:\n    - { label: Ask, effects: [{ kind: adjustAttitude, npc: wraith, by: 1 }, $TO_END] }\n")
        val expected = inAdventure("scenes.yaml", "unknown NPC \"ghost\"", "unknown NPC \"wraith\"")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene names what the encounters it starts fight, and the checks its choices ask`() {
        // Given
        val storage = aGateScene(
            "  choices:\n    - { label: Fight, effects: [{ kind: startEncounter, encounter: gate }, $TO_END] }\n" +
                "    - { label: Roll, check: { risk: high }, results: { notMiss: [$TO_END], miss: [$TO_END] } }\n",
        )
        val expected = listOf(foe("x"), foe("y")) to listOf(D6Check(Risk.High))

        // When
        val actual = storage.read().start().let { it.named to it.checks }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter's headings are the story's, never handed to its rule system`() {
        // Given
        val storage = aGateScene("  choices:\n    - { label: Fight, effects: [{ kind: startEncounter, encounter: gate }, $TO_END] }\n")
        val story = D6Story()
        val expected = "encounter gate id,foes"

        // When
        storage.read(story = story)
        val actual = story.asked.single { it.startsWith("encounter") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `headings that are not a list of words are told where they are written`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "scenes.yaml" to "- { id: start, text: S, library: 'b/0001' }\n",
                "npcs.yaml" to "- { id: sage, name: S, pronouns: P, motive: M, library: [''] }\n",
                "encounters.yaml" to "- { id: gate, foes: [a:foe/x], library: [1] }\n",
                "foes/a.yaml" to FOES,
            ),
        )
        val expected = inAdventure("scenes.yaml", "0.library: expected a list, found text") +
            inAdventure("npcs.yaml", "sage: 0.library.0: must be at least 1 character long") +
            inAdventure("encounters.yaml", "0.library.0: expected text, found a number") +
            // The start, refused, is no scene to start at or to end in.
            inAdventure("adventure.yaml", "unknown scene \"start\"") +
            inAdventure("scenes.yaml", "no reachable ending: at least one scene must have no choices")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
