package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether D&D takes an entry the importer drafted.
class DndImportSystemTest {
    // The SRD's first spell, as it ships.
    private fun acidArrow(): Value.Mapping {
        val spells = File(System.getProperty("reroll.repository"), "plugins/rules/srd52/spells/core.yaml").readText()
        return checkNotNull((readYamlValue(spells) as? Value.Sequence)?.items?.firstOrNull() as? Value.Mapping)
    }

    @Test
    fun `an entry d&d reads is accepted and one with a key it does not know is not`() {
        // Given
        val spell = acidArrow()
        val misnamed = Value.Mapping(spell.entries + ("castingTimes" to Value.Text("Action")))
        val expected = listOf(true, false)

        // When
        val actual = listOf(DndImportSystem(emptyList(), null).refusals("spells", spell).isEmpty(), DndImportSystem(emptyList(), null).refusals("spells", misnamed).isEmpty())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry is read as an entry of its own folder`() {
        // Given
        val expected = false

        // When
        val actual = DndImportSystem(emptyList(), null).refusals("monsters", acidArrow()).isEmpty()

        // Then
        assertEquals(expected, actual)
    }
}
