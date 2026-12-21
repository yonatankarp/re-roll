package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.Checked
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import kotlin.test.Test
import kotlin.test.assertEquals

// An encoding written ahead of time is well formed where D&D's own reader reads it, whatever the schema the first
// drafts were written against says.
class ProvidedSpellTest {
    private val chainSpark = splitSpells(
        "Chain Spark\nLevel 2 Evocation (Wizard)\nCasting Time: Action\nRange: 60 feet\nComponents: V, S\nDuration: Instantaneous\n" +
            "Two creatures within 30 feet of each other make a Dexterity saving throw, taking 2d6 Lightning damage on a failed save.\n",
    ).single()

    private fun encoding(yaml: String): Value = readYamlValue(yaml)

    // What the check gave: the encoding it took, as its file would print it, or the problems it found.
    private fun checked(yaml: String): Pair<String?, List<String>> = when (val check = SpellImportKind.validateProvided(encoding(yaml), chainSpark)) {
        is Checked.Passed -> yamlText(check.encoding) to emptyList()
        is Checked.Rejected -> null to check.problems
    }

    @Test
    fun `targets kept near each other are taken as written with no default filled`() {
        // Given
        val written = "encoding:\n  targeting: { creatures: 2, range: 60, side: enemy, within: 30 }\n" +
            "  resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: lightning }] }\n"
        val expected = yamlText(encoding(written)) to emptyList<String>()

        // When
        val actual = checked(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount with nothing in it is refused by the reader before any check of its own`() {
        // Given
        val written = "encoding:\n  targeting: { creatures: 1, range: 60, side: ally }\n" +
            "  resolution: { kind: automatic, effects: [{ kind: modifier, duration: instantaneous, modifier: { kind: bonus, to: attacks, amount: {} } }] }\n"
        val expected = null to listOf("activation.resolution.effects.0.modifier.amount: not written in any way allowed here")

        // When
        val actual = checked(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mechanics the reader refuses are rejected with its flaws and no check of their purpose`() {
        // Given
        val written = "mechanics: { automation: text, activation: { cost: [nap], targeting: { self: true }, resolution: { kind: automatic, effects: [] } } }\n"
        val expected = null to listOf("activation.cost.0: must be one of \"action\", \"bonusAction\", \"reaction\", \"slot\"")

        // When
        val actual = checked(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encoding that is no map and one whose encoding is neither a map nor null are rejected`() {
        // Given
        val expected = listOf(
            null to listOf("An encoding must be a map."),
            null to listOf("An encoding is a map or null.", "Unrecognized key: \"spare\""),
            null to listOf("An encoding needs its targeting and resolution."),
            null to listOf("The mechanics must be a map."),
        )

        // When
        val actual = listOf("[]\n", "encoding: 3\nspare: 1\n", "encoding: { targeting: { self: true } }\n", "mechanics: 3\n").map(::checked)

        // Then
        assertEquals(expected, actual)
    }
}
