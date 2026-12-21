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
}
