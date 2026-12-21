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
            "n: 0.attitude: expected a number, found text",
            "n: 0.knows.0: must be lowercase words with dashes",
            "n: 0.statsId: must look like plugin:kind/name",
            "o: 1.name: must be at least 1 character long",
            "o: 1.attitude: must be a whole number",
            "o: 1.knows: expected a list, found text",
            "p: 2.pronouns: missing, expected text",
            "p: 2.motive: missing, expected text",
            "3: expected a map, found a number",
            "q: 4.name: expected text, found a list",
            "q: 4.name: must list at least 1 item",
            "q: 4.pronouns: must be at least 1 character long",
            "q: 4.motive: expected text, found a list",
            "q: 4.knows.0: expected text, found a number",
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
            "f/c: 0.clocks.0.max: must be at least 1",
            "f/c: 0.clocks.0.at.0.value: must be at least 1",
            "g: 1.goal: must be at least 1 character long",
            "g: 1.clocks: expected a list, found text",
            "h/d: 2.clocks.0.label: must be at least 1 character long",
            "h/d: 2.clocks.0.max: must be a whole number",
            "h/d: 2.clocks.0: unknown key \"x\"",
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
            "s: 0.spoilerTerms.0: must be at least 1 character long",
            "s: 0.clues: must list at least 2 items",
            "t: 1.clues.0.text: missing, expected text",
            "t: 1.clues.1: expected a map, found text",
            "u: 2.truth: must be at least 1 character long",
            "u: 2.clues: expected a list, found text",
            "u: 2.clues: must be at least 2 characters long",
            "v: 3.clues.0: expected a map, found text",
            "v: 3.clues: must list at least 2 items",
            "w: 4.clues: expected a list, found a number",
            "x: 5.clues: expected a list, found text",
            "y: 6.truth: expected text, found a list",
            "y: 6.truth: must list at least 1 item",
            "y: 6.clues: expected a list, found null",
            "z: 7.truth: expected text, found a list",
            "z: 7.clues: expected a list, found a map",
            "e: 8.clues: expected a list, found text",
            "e: 8.clues: must be at least 2 characters long",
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
            "0.options.0.weight: must be more than 0",
            "0.options: must list at least 2 items",
            "1.options.0.effects: must list at least 1 item",
            "1.options.1.id: must be lowercase words with dashes",
            "1.options.1.weight: must be a whole number",
            "2.options.0.id: missing, expected text",
            "2.options.1: expected a map, found text",
        ) + inAdventure(
            "beats.yaml",
            "0.when: not written in any way allowed here",
            "0.weight: must be more than 0",
            "1.scene: missing, expected text",
            "1.weight: must be more than 0",
            "1: unknown key \"x\"",
            "2.weight: must be a whole number",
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
            "0.onVictory: expected a list, found text",
            "0.onDefeat.0.kind: must be one of \"setFlag\", \"goto\", \"advanceClock\", " +
                "\"adjustAttitude\", \"adjustResource\", \"startEncounter\", \"reveal\", \"system\"",
            "0.onFlee.0.scene: missing, expected text",
            "1: expected a map, found text",
            "2: expected a map, found null",
            "3: expected a map, found a list",
            "4.id: expected text, found a number",
            "5.onVictory: must list at least 1 item",
            "6.id: missing, expected text",
            "6.foes.0: must look like plugin:kind/name",
        ) to listOf("encounter a number id,foes,extra", "encounter nothing foes")

        // When
        val actual = storage.read(story = story).issues() to story.asked

        // Then
        assertEquals(expected, actual)
    }
}
