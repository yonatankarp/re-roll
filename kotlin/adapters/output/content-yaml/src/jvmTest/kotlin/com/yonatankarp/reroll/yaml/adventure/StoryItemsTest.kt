package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

// Each item of a story file is read key by key, and one that does not read well is left out, every flaw of it told
// at its place. A length is asked of whatever has one, so text where a list should be is told how long it is too.
class StoryItemsTest {
    @Test
    fun `each flaw of an NPC is told at its place`() {
        // Given
        val storage = anAdventureWith(
            "npcs.yaml",
            "- { id: n, name: N, pronouns: p, motive: m, attitude: x, knows: [A], statsId: bad }\n" +
                "- { id: o, name: '', pronouns: p, motive: m, knows: x, attitude: 1.5 }\n- { id: p, name: P }\n- 3\n" +
                "- { id: q, name: [], pronouns: '', motive: [a], knows: [1] }\n",
        )
        val expected = inAdventure(
            "npcs.yaml",
            "0.attitude: Invalid input: expected number, received string",
            "0.knows.0: must be lowercase words with dashes",
            "0.statsId: must look like plugin:kind/name",
            "1.name: Too small: expected string to have >=1 characters",
            "1.attitude: Invalid input: expected int, received number",
            "1.knows: Invalid input: expected array, received string",
            "2.pronouns: Invalid input: expected string, received undefined",
            "2.motive: Invalid input: expected string, received undefined",
            "3: Invalid input: expected object, received number",
            "4.name: Invalid input: expected string, received array",
            "4.name: Too small: expected array to have >=1 items",
            "4.pronouns: Too small: expected string to have >=1 characters",
            "4.motive: Invalid input: expected string, received array",
            "4.knows.0: Invalid input: expected string, received number",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each flaw of a faction and its clocks is told at its place`() {
        // Given
        val storage = anAdventureWith(
            "factions.yaml",
            "- { id: f, name: F, goal: G, clocks: [{ id: c, label: L, max: 0, at: [{ value: 0, effects: " +
                "[{ kind: goto, scene: start }] }] }] }\n- { id: g, name: G, goal: '', clocks: x }\n" +
                "- { id: h, name: H, goal: G, clocks: [{ id: d, label: '', max: 1.5, x: 1 }] }\n",
        )
        val expected = inAdventure(
            "factions.yaml",
            "0.clocks.0.max: Too small: expected number to be >=1",
            "0.clocks.0.at.0.value: Too small: expected number to be >=1",
            "1.goal: Too small: expected string to have >=1 characters",
            "1.clocks: Invalid input: expected array, received string",
            "2.clocks.0.label: Too small: expected string to have >=1 characters",
            "2.clocks.0.max: Invalid input: expected int, received number",
            "2.clocks.0: Unrecognized key: \"x\"",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each flaw of a secret is told at its place and its clues are counted whatever they are`() {
        // Given
        val storage = anAdventureWith(
            "secrets.yaml",
            "- { id: s, truth: T, clues: [{ scene: start, text: C }], spoilerTerms: [''] }\n" +
                "- { id: t, truth: T, clues: [{ scene: start }, x] }\n- { id: u, truth: '', clues: x }\n" +
                "- { id: v, truth: T, clues: [x] }\n- { id: w, truth: T, clues: 5 }\n- { id: x, truth: T, clues: abc }\n" +
                "- { id: y, truth: [], clues: ~ }\n- { id: z, truth: [1], clues: {} }\n- { id: e, truth: T, clues: '😀' }\n",
        )
        val expected = inAdventure(
            "secrets.yaml",
            "0.spoilerTerms.0: Too small: expected string to have >=1 characters",
            "0.clues: Too small: expected array to have >=2 items",
            "1.clues.0.text: Invalid input: expected string, received undefined",
            "1.clues.1: Invalid input: expected object, received string",
            "2.truth: Too small: expected string to have >=1 characters",
            "2.clues: Invalid input: expected array, received string",
            "2.clues: Too small: expected string to have >=2 characters",
            "3.clues.0: Invalid input: expected object, received string",
            "3.clues: Too small: expected array to have >=2 items",
            "4.clues: Invalid input: expected array, received number",
            "5.clues: Invalid input: expected array, received string",
            "6.truth: Invalid input: expected string, received array",
            "6.truth: Too small: expected array to have >=1 items",
            "6.clues: Invalid input: expected array, received null",
            "7.truth: Invalid input: expected string, received array",
            "7.clues: Invalid input: expected array, received object",
            "8.clues: Invalid input: expected array, received string",
            "8.clues: Too small: expected string to have >=2 characters",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each flaw of a variant and a beat is told at its place`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "variants.yaml" to "- { id: v, options: [{ id: o, weight: 0, effects: [{ kind: goto, scene: start }] }] }\n" +
                    "- { id: w, options: [{ id: o, effects: [] }, { id: P, weight: 1.5, effects: " +
                    "[{ kind: goto, scene: start }] }] }\n- { id: x, options: [{ effects: [{ kind: goto, scene: start }] }, x] }\n",
                "beats.yaml" to "- { id: b, scene: start, weight: -1, when: { kind: flag, flag: f, is: 1 } }\n" +
                    "- { id: c, weight: 0, x: 1 }\n- { id: d, scene: start, weight: 1.5 }\n",
            ),
        )
        val expected = inAdventure(
            "variants.yaml",
            "0.options.0.weight: Too small: expected number to be >0",
            "0.options: Too small: expected array to have >=2 items",
            "1.options.0.effects: Too small: expected array to have >=1 items",
            "1.options.1.id: must be lowercase words with dashes",
            "1.options.1.weight: Invalid input: expected int, received number",
            "2.options.0.id: Invalid input: expected string, received undefined",
            "2.options.1: Invalid input: expected object, received string",
        ) + inAdventure(
            "beats.yaml",
            "0.when: Invalid input",
            "0.weight: Too small: expected number to be >0",
            "1.scene: Invalid input: expected string, received undefined",
            "1.weight: Too small: expected number to be >0",
            "1: Unrecognized key: \"x\"",
            "2.weight: Invalid input: expected int, received number",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // The rule system reads an encounter only once what the story does when it ends reads well.
    @Test
    fun `each flaw of an encounter is told at its place and the system reads only one whose ends read well`() {
        // Given
        val storage = anAdventureWith(
            "encounters.yaml",
            "- { id: e, foes: [a:foe/x], onVictory: x, onDefeat: [{ kind: nope }], onFlee: [{ kind: goto }] }\n" +
                "- x\n- ~\n- [1]\n- { id: 1, foes: [a:foe/x], extra: 2, onVictory: [{ kind: goto, scene: start }] }\n" +
                "- { id: f, foes: [] , onVictory: [] }\n- { foes: [bad] }\n",
        )
        val story = D6Story()
        val expected = inAdventure(
            "encounters.yaml",
            "0.onVictory: Invalid input: expected array, received string",
            "0.onDefeat.0.kind: Invalid discriminator value. Expected 'setFlag' | 'goto' | 'advanceClock' | " +
                "'adjustAttitude' | 'adjustResource' | 'startEncounter' | 'reveal' | 'system'",
            "0.onFlee.0.scene: Invalid input: expected string, received undefined",
            "1: Invalid input: expected object, received string",
            "2: Invalid input: expected object, received null",
            "3: Invalid input: expected object, received array",
            "4.id: Invalid input: expected string, received number",
            "5.onVictory: Too small: expected array to have >=1 items",
            "6.id: Invalid input: expected string, received undefined",
            "6.foes.0: must look like plugin:kind/name",
        ) to listOf("encounter number id,foes,extra", "encounter undefined foes")

        // When
        val actual = storage.read(story = story).issues() to story.asked

        // Then
        assertEquals(expected, actual)
    }
}
