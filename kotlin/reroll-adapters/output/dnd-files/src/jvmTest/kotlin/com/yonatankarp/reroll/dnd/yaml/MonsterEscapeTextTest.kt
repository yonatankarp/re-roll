package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// The escape DC a shipped stat block's grapple plays at is the one its printed text gives on that action's own line.
class MonsterEscapeTextTest {
    @Test
    fun `each grappling action the srd ships prints the escape DC it plays at on a line of its own`() {
        // Given
        val printed = printedTexts()
        val expected = emptyList<String>()

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }.flatMap { entry ->
            val lines = printed[entry.id.toString()].orEmpty().lines()
            entry.monster.actions.mapNotNull { action ->
                val grapple = action.grapple ?: return@mapNotNull null
                val line = lines.firstOrNull { it.startsWith("${action.name}.") || it.startsWith("${action.name} (") }
                "${entry.id}: ${action.name}".takeUnless { line?.contains("escape DC ${grapple.escape.value}", ignoreCase = true) == true }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Each shipped stat block's printed text by its id.
    private fun printedTexts(): Map<String, String> =
        SRD52.resolve("monsters").listDirectoryEntries("*.yaml")
            .flatMap { (readYaml(it.readText()) as? Yaml.Sequence)?.items.orEmpty() }
            .mapNotNull { it as? Yaml.Mapping }
            .mapNotNull { monster ->
                val field = monster.entries.toMap()
                val id = (field["id"] as? Yaml.Text)?.text
                val text = (field["text"] as? Yaml.Text)?.text
                if (id == null || text == null) null else id to text
            }
            .toMap()
}
