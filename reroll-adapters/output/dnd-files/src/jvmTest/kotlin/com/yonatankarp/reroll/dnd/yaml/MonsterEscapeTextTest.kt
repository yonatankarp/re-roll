package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped stat block's grapple prints its escape DC on that action's own line, the one it plays at where it plays.
class MonsterEscapeTextTest {
    @Test
    fun `each action the srd ships that grapples prints an escape DC on a line of its own`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = writtenMonsters().flatMap { monster ->
            val lines = monster.text.lines()
            monster.actions.filter { grapples(it.second) }.map { it.first }
                .filterNot { name -> lineOf(lines, name)?.let { ESCAPE.containsMatchIn(it) } == true }
                .map { "${monster.id}: $it" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each grapple the srd ships plays at the escape DC its line prints`() {
        // Given
        val printed = writtenMonsters().associate { it.id to it.text.lines() }
        val expected = emptyList<String>()

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }.flatMap { entry ->
            entry.monster.actions.mapNotNull { action ->
                val grapple = action.grapple ?: return@mapNotNull null
                val line = lineOf(printed[entry.id.toString()].orEmpty(), action.name)
                "${entry.id}: ${action.name}".takeUnless { line?.contains("escape DC ${grapple.escape.value}", ignoreCase = true) == true }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // A stat block as its file writes it: its id, its printed text, and each action's name with what it does.
    private class Written(val id: String, val text: String, val actions: List<Pair<String, Yaml>>)

    private fun writtenMonsters(): List<Written> =
        SRD52.resolve("monsters").listDirectoryEntries("*.yaml")
            .flatMap { (readYaml(it.readText()) as? Yaml.Sequence)?.items.orEmpty() }
            .mapNotNull { it as? Yaml.Mapping }
            .mapNotNull { monster ->
                val field = monster.entries.toMap()
                val id = (field["id"] as? Yaml.Text)?.text
                val text = (field["text"] as? Yaml.Text)?.text
                val actions = (field["actions"] as? Yaml.Sequence)?.items.orEmpty().mapNotNull { it as? Yaml.Mapping }.mapNotNull { action ->
                    (action.entries.toMap()["name"] as? Yaml.Text)?.text?.let { it to action }
                }
                if (id == null || text == null) null else Written(id, text, actions)
            }

    // Whether anything written in [value] leaves its target Grappled.
    private fun grapples(value: Yaml): Boolean = when (value) {
        is Yaml.Mapping -> value.entries.toMap().let { (it["kind"] as? Yaml.Text)?.text == "applyCondition" && (it["condition"] as? Yaml.Text)?.text == "grappled" } ||
            value.entries.any { grapples(it.second) }
        is Yaml.Sequence -> value.items.any(::grapples)
        is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
    }

    private fun lineOf(lines: List<String>, name: String): String? = lines.firstOrNull { it.startsWith("$name.") || it.startsWith("$name (") }

    private val ESCAPE = Regex("""\bescape DC \d+""", RegexOption.IGNORE_CASE)
}
