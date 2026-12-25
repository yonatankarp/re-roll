package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.Checked
import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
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
        is Checked.Rejected -> null to check.problems.map { it.message }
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
    fun `an amount with nothing in it is refused by the reader before any check of its own, at its place in the format`() {
        // Given
        val written = "encoding:\n  targeting: { creatures: 1, range: 60, side: ally }\n" +
            "  resolution: { kind: automatic, effects: [{ kind: modifier, duration: instantaneous, modifier: { kind: bonus, to: attacks, amount: {} } }] }\n"
        val expected = null to listOf("encoding.resolution.effects.0.modifier.amount: not written in any way allowed here")

        // When
        val actual = checked(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling the reader refuses is told at its place in the format and dice it refuses as dice the text does not write`() {
        // Given
        val written = "encoding:\n  targeting: { creatures: 2, range: 60, side: enemy, within: 30 }\n" +
            "  resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: lightning }, " +
            "{ amount: { dice: 1d7 }, type: lightning }, { amount: { dice: 1d7 }, type: lightning }] }\n" +
            "  upcast: { perSlotLevel: { addDice: 1d7 } }\n"
        val expected = null to listOf(
            "The dice 1d7 don't appear in the spell's text.",
            "The dice 1d7 don't appear in the spell's text.",
            "encoding.upcast.perSlotLevel.addDice",
        )

        // When
        val actual = checked(written).let { (taken, problems) -> taken to problems.map { it.substringBefore(": ") } }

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
    fun `mechanics written by hand keep what the spell's costly components are worth and consume`() {
        // Given
        val written = "mechanics:\n  automation: partial\n" +
            "  activation: { cost: [action, slot], targeting: { self: true }, resolution: { kind: automatic, effects: [] } }\n" +
            "  material: { costGp: 30, consumedGp: 20 }\n"
        val expected = yamlText(encoding(written)) to emptyList<String>()

        // When
        val actual = checked(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a costly component the reader refuses is rejected at its key`() {
        // Given
        val written = "mechanics:\n  automation: partial\n" +
            "  activation: { cost: [action, slot], targeting: { self: true }, resolution: { kind: automatic, effects: [] } }\n" +
            "  material: { costGp: 20, consumedGp: 30 }\n"

        // When
        val actual = checked(written).let { (taken, problems) -> taken to problems.map { it.substringBefore(": ") } }

        // Then
        assertEquals(null to listOf("material.consumedGp"), actual)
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

    @Test
    fun `a key the format does not have is told at the encoding it is in and one beside the encoding at the whole`() {
        // Given
        val written = "encoding:\n  targeting: { creatures: 2, range: 60, side: enemy }\n" +
            "  resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: lightning }] }\n" +
            "  sparks: 3\nspare: 1\n"
        val expected = listOf(Checked.Problem("Unrecognized key: \"sparks\"", "encoding"), Checked.Problem("Unrecognized key: \"spare\""))

        // When
        val actual = (SpellImportKind.validateProvided(encoding(written), chainSpark) as? Checked.Rejected)?.problems

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `unknown keys inside and outside mechanics the reader refuses are told inner first then the reader's flaws`() {
        // Given
        val written = "mechanics: { automation: partial, bogus: 1, activation: { cost: [nap], targeting: { self: true }, " +
            "resolution: { kind: automatic, effects: [] } } }\nspare: 1\n"
        val expected = null to listOf(
            "Unrecognized key: \"bogus\"",
            "Unrecognized key: \"spare\"",
            "activation.cost.0: must be one of \"action\", \"bonusAction\", \"reaction\", \"slot\"",
        )

        // When
        val actual = checked(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a penalty is a bonus below zero whose number the text writes without its sign`() {
        // Given
        val dullEdge = splitSpells(
            "Dull Edge\nLevel 1 Enchantment (Wizard)\nCasting Time: Action\nRange: 60 feet\nComponents: V, S\nDuration: Instantaneous\n" +
                "One creature you can see subtracts 2 from its attack rolls.\n",
        ).single()
        val written = "encoding:\n  targeting: { creatures: 1, range: 60, side: enemy }\n" +
            "  resolution: { kind: automatic, effects: [{ kind: modifier, duration: instantaneous, modifier: { kind: bonus, to: attacks, amount: { bonus: { base: -2 } } } }] }\n"
        val expected = jsonText(
            readJsonValue(
                """{"encoding":{"targeting":{"creatures":1,"range":60,"side":"enemy"},"resolution":{"kind":"automatic","damage":[],""" +
                    """"effects":[{"kind":"modifier","modifier":{"kind":"bonus","to":"attacks","amount":{"bonus":{"base":-2,"add":[]}}},""" +
                    """"duration":"instantaneous"}]}}}""",
            ),
        )

        // When
        val check = SpellImportKind.validateProvided(encoding(written), dullEdge)
        val actual = (check as? Checked.Passed)?.encoding?.let(::jsonText) ?: (check as? Checked.Rejected)?.problems?.map { it.message }.toString()

        // Then
        assertEquals(expected, actual)
    }

    // A made-up cantrip whose attack is made with the weapon used to cast it, and one that makes a spell attack with what
    // it summons: only the first is refused as a spell attack.
    private fun attackProblems(sentence: String): List<String> {
        val cantrip = splitSpells(
            "Brass Edge\nEvocation Cantrip (Wizard)\nCasting Time: Action\nRange: Touch\nComponents: S\nDuration: Instantaneous\n$sentence\n",
        ).single()
        val written = "encoding:\n  targeting: { creatures: 1, range: 5, side: enemy }\n" +
            "  resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d8 }, type: thunder }] }\n"
        return (SpellImportKind.validateProvided(encoding(written), cantrip) as? Checked.Rejected)?.problems.orEmpty().map { it.message }
    }

    @Test
    fun `an attack made with a weapon is refused as a spell attack, a spell attack made with a summoned thing is not`() {
        // Given
        val expected = listOf(
            listOf("The spell's attack is made with a weapon, not as a spell attack."),
            listOf("The spell's attack is made with a weapon, not as a spell attack."),
            emptyList(),
        )

        // When
        val actual = listOf(
            "You swing the weapon used in the casting and make a melee attack with it, dealing 1d8 Thunder damage on a hit.",
            "You make one attack with the weapon used in the casting, dealing 1d8 Thunder damage on a hit.",
            "A brass blade appears, and you make a melee spell attack with it, dealing 1d8 Thunder damage on a hit.",
        ).map(::attackProblems)

        // Then
        assertEquals(expected, actual)
    }
}
