package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A block that cannot be read whole is left out, and the page's other monsters read as ever.
class MalformedBlocksTest {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")
    private val page = File(folder, "pages/ember-oddities.html").readText()
    private val reads = (readYamlValue(File(folder, "monsters/ember-oddities.json").readText()) as Value.Sequence).items.filterIsInstance<Value.Mapping>()

    @Test
    fun `a block whose dexterity is no number and prints no initiative is left out and the rest of the page kept`() {
        // Given
        val expected = listOf("ember-cub")

        // When
        val actual = parseMonstersFromHtml(page, "ember-bestiary", null).map { it.slug }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster beside a malformed block reads as it would alone`() {
        // Given
        val expected = jsonText(reads.first { (it["slug"] as Value.Text).text == "ember-cub" }["entry"] ?: Value.Null)

        // When
        val actual = jsonText(parseMonstersFromHtml(page, "ember-bestiary", null).first().entry)

        // Then
        assertEquals(expected, actual)
    }
}
