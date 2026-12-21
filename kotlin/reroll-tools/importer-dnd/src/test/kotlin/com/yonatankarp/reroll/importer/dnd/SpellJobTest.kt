package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.Checked
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// What a model is asked for a spell, and how its answer is checked.
class SpellJobTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/encodings")

    @Test
    fun `mechanics written by hand are taken ahead of time but never from a model`() {
        // Given
        val handFire = SpellImportKind.split(fixtures.resolve("ember-spells.txt").readText()).first { it.slug == "hand-fire" }
        val mechanics = checkNotNull((readJsonValue(fixtures.resolve("ember-spells.encodings.json").readText()) as? Value.Mapping)?.get("hand-fire"))
        val expected = true to false

        // When
        val actual = (SpellImportKind.validateProvided(mechanics, handFire) is Checked.Passed) to
            (SpellImportKind.job(handFire).validate(mechanics) is Checked.Passed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a model's dice that the spell's text does not write are told so whatever die they name`() {
        // Given
        val glowBolt = SpellImportKind.split(fixtures.resolve("ember-spells.txt").readText()).first { it.slug == "glow-bolt" }
        val dice = listOf("1d7", "2d10")
        val answers = dice.map { written ->
            readJsonValue(
                """{"encoding":{"targeting":{"creatures":1,"range":120,"side":"enemy"},"resolution":{"kind":"attack",""" +
                    """"attack":{"type":"spell"},"damage":[{"amount":{"dice":"$written"},"type":"radiant"}]}}}""",
            )
        }
        val expected = dice.map { listOf("The dice $it don't appear in the spell's text.") }

        // When
        val actual = answers.map { (SpellImportKind.job(glowBolt).validate(checkNotNull(it)) as? Checked.Rejected)?.problems }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a model's creature type that is not one of the rules' own is rejected`() {
        // Given
        val glowBolt = SpellImportKind.split(fixtures.resolve("ember-spells.txt").readText()).first { it.slug == "glow-bolt" }
        val types = listOf("Undead", "humanoids", "dragonkin", "undead")
        val answers = types.map { type ->
            readJsonValue(
                """{"encoding":{"targeting":{"creatures":1,"range":120,"side":"enemy","creatureTypes":["$type"]},"resolution":""" +
                    """{"kind":"attack","attack":{"type":"spell"},"damage":[{"amount":{"dice":"1d10"},"type":"radiant"}]}}}""",
            )
        }
        val expected = listOf(true, true, true, false)

        // When
        val actual = answers.map { SpellImportKind.job(glowBolt).validate(it) is Checked.Rejected }

        // Then
        assertEquals(expected, actual)
    }
}
