package com.yonatankarp.reroll.dnd.yaml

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
}
