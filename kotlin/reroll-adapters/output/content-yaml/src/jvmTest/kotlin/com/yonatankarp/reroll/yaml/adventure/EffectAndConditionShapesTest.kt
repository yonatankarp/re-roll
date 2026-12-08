package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

private const val KINDS_OF_EFFECT =
    "'setFlag' | 'goto' | 'advanceClock' | 'adjustAttitude' | 'adjustResource' | 'startEncounter' | 'reveal' | 'system'"

// An effect is read by its kind, and a condition as one thing asked, all of a list of them, or any. Where a clock's
// threshold sets one off, nothing else is read in its place, so every flaw of an effect is told as it is; a condition
// is read three ways, so one that none of them reads as what it asks for is told no more than that.
class EffectAndConditionShapesTest {
    // Clock c of faction f with a threshold for each of [effects], each written as a list or as it is.
    private fun aClockSettingOff(effects: List<String>) = anAdventureWith(
        "factions.yaml",
        "- id: f\n  name: F\n  goal: G\n  clocks:\n    - id: c\n      label: L\n      max: 4\n      at:\n" +
            effects.joinToString("") { "        - { value: 1, effects: $it }\n" },
    )

    @Test
    fun `each flaw of an effect is told at its place`() {
        // Given
        val storage = aClockSettingOff(
            listOf(
                "[{ kind: nope }]", "[{ scene: x }]", "[x]", "[~]", "[{ kind: goto }]", "[{ kind: goto, scene: 1 }]",
                "[{ kind: system, effect: x }]", "[{ kind: system, effect: 1, args: 1 }]",
                "[{ kind: setFlag, flag: f, value: 1 }]", "[{ kind: adjustAttitude, npc: n }]",
                "[{ kind: reveal, secret: s, x: 1 }]", "x", "{ a: 1 }", "[]",
            ),
        )
        val expected = inAdventure(
            "factions.yaml",
            "0.clocks.0.at.0.effects.0.kind: Invalid discriminator value. Expected $KINDS_OF_EFFECT",
            "0.clocks.0.at.1.effects.0.kind: Invalid discriminator value. Expected $KINDS_OF_EFFECT",
            "0.clocks.0.at.2.effects.0: Invalid input: expected object, received string",
            "0.clocks.0.at.3.effects.0: Invalid input: expected object, received null",
            "0.clocks.0.at.4.effects.0.scene: Invalid input: expected string, received undefined",
            "0.clocks.0.at.5.effects.0.scene: Invalid input: expected string, received number",
            "0.clocks.0.at.6.effects.0.args: Invalid input: expected nonoptional, received undefined",
            "0.clocks.0.at.7.effects.0.effect: Invalid input: expected string, received number",
            "0.clocks.0.at.8.effects.0.value: Invalid input: expected boolean, received number",
            "0.clocks.0.at.9.effects.0.by: Invalid input: expected number, received undefined",
            "0.clocks.0.at.10.effects.0: Unrecognized key: \"x\"",
            "0.clocks.0.at.11.effects: Invalid input: expected array, received string",
            "0.clocks.0.at.12.effects: Invalid input: expected array, received object",
            "0.clocks.0.at.13.effects: Too small: expected array to have >=1 items",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition is told its flaws only when one way reads it as what it asks for`() {
        // Given
        val conditions = listOf(
            "{ kind: flag, flag: f, x: 1 }", "{ kind: clock, clock: c, x: 1 }", "{ all: [{ kind: flag, flag: f }], x: 1 }",
            "{ all: [{ kind: flag, flag: f }], any: [{ kind: flag, flag: f }] }", "{ kind: clock, clock: c, atLeast: 1.5 }",
            "{ kind: flag, flag: F, y: 2 }", "{ kind: system, predicate: x }", "{ all: [] }",
            "{ kind: visited, scene: start, atLeast: 0 }", "{ kind: flag, flag: f, is: 1 }", "{ kind: nope }", "x",
            "{ any: [{ kind: nope }] }",
        )
        val storage = anAdventureWith(
            "beats.yaml",
            conditions.withIndex().joinToString("") { (place, it) -> "- { id: b$place, scene: start, when: $it }\n" },
        )
        val expected = inAdventure(
            "beats.yaml",
            "0.when: Unrecognized key: \"x\"",
            "1.when: Unrecognized key: \"x\"",
            "1.when: needs atLeast or atMost",
            "2.when: Unrecognized key: \"x\"",
            "3.when: Invalid input",
            "4.when: Invalid input",
            "5.when.flag: must be lowercase words with dashes",
            "5.when: Unrecognized key: \"y\"",
            "6.when: Invalid input",
            "7.when.all: Too small: expected array to have >=1 items",
            "8.when.atLeast: Too small: expected number to be >=1",
            "9.when: Invalid input",
            "10.when: Invalid input",
            "11.when: Invalid input",
            "12.when: Invalid input",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
