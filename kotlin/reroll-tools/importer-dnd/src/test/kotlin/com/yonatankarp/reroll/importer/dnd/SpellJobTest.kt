package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.draft.Checked
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import com.yonatankarp.reroll.importer.draft.Verdict
import com.yonatankarp.reroll.yaml.plugin.Problem
import java.io.File
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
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
        val actual = answers.map { (SpellImportKind.job(glowBolt).validate(checkNotNull(it)) as? Checked.Rejected)?.problems?.map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a model's creature type that is not one of the rules' own is told as D&D's reader refuses it`() {
        // Given
        val glowBolt = SpellImportKind.split(fixtures.resolve("ember-spells.txt").readText()).first { it.slug == "glow-bolt" }
        val types = listOf("Undead", "humanoids", "dragonkin", "undead")
        val answers = types.map { type ->
            readJsonValue(
                """{"encoding":{"targeting":{"creatures":1,"range":120,"side":"enemy","creatureTypes":["$type"]},"resolution":""" +
                    """{"kind":"attack","attack":{"type":"spell"},"damage":[{"amount":{"dice":"1d10"},"type":"radiant"}]}}}""",
            )
        }
        val refused = listOf("encoding.targeting.creatureTypes.0: " + Problem.NotOneOf(DndWords.creatureTypes).message)
        val expected = listOf(refused, refused, refused, null)

        // When
        val actual = answers.map { (SpellImportKind.job(glowBolt).validate(it) as? Checked.Rejected)?.problems?.map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a difference counts where its quote's words are in the text whatever its case and punctuation`() {
        // Given
        val glowBolt = SpellImportKind.split(fixtures.resolve("ember-spells.txt").readText()).first { it.slug == "glow-bolt" }
        val verdict = readJsonValue("""{"differences":[{"quote":"On a hit, it takes 1d10 Radiant damage.","problem":"The hit is left out."}]}""")
        val expected = Verdict.Problem("The hit is left out.")

        // When
        val actual = SpellImportKind.job(glowBolt).review.judge(verdict)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the model's schemas are the ones committed byte for byte`() {
        // Given
        val resource = { name: String -> checkNotNull(SpellImportKind::class.java.getResourceAsStream(name)).use { it.readBytes() } }
        val expected = listOf(
            "dff041237cf01e5f63c936d15cf1e36ce4b61d4ad0c4369910813525c6e5c057",
            "45d9c13178c88725b1eeca58d1d62455d952080a2550981146931dceec2bcae0",
        )

        // When
        val actual = listOf(
            GZIPInputStream(resource("spell-draft-schema.json.gz").inputStream()).use { it.readBytes() },
            resource("spell-verdict-schema.json"),
        ).map { bytes -> MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) } }

        // Then
        assertEquals(expected, actual)
    }
}
