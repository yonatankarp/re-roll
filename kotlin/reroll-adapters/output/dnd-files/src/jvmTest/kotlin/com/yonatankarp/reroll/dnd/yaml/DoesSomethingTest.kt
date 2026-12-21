package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a shipped spell's resolution does anything in a fight, as its file writes it.
class DoesSomethingTest {
    @Test
    fun `every shipped spell with an activation does something exactly where the recorded list says`() {
        // Given
        val listed = requireNotNull(object {}.javaClass.getResource("/spells-that-do-something.txt")) { "No list" }.readText()
        val expected = listed.lines().filter { it.isNotBlank() }.associate { line ->
            line.substringBefore(": ") to line.substringAfter(": ").toBooleanStrict()
        }
        val spells = readYaml(SRD52.resolve("spells/core.yaml").readText()).items.map { it.map }

        // When
        val actual = spells.filter { it["activation"] != null }.associate { spell ->
            spell["id"].text.orEmpty().substringAfter("/") to doesSomething(spell["activation"]["resolution"].map)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resolution does something only where what it deals or does acts`() {
        // Given
        val text = requireNotNull(object {}.javaClass.getResource("/resolutions-that-do-something.json")) { "No resolutions" }.readText()
        val rows = readYaml(text).map.entries.toMap()
        val expected = rows.mapValues { (_, row) -> row["out"] == Yaml.TrueOrFalse(true) }

        // When
        val actual = rows.mapValues { (_, row) -> doesSomething(row["resolution"].map) }

        // Then
        assertEquals(expected, actual)
    }
}
