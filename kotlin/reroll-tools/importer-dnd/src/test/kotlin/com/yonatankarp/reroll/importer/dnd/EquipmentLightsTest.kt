package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's light gear given the light the rules it requires shed or kindle, each key only where the page's own text
// bears it out: the invented page `equipment/ember-lights.html` read beside the invented rules `ember-lights.rules.yaml`.
class EquipmentLightsTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/equipment")
    private val rules = (readYamlValue(fixtures.resolve("ember-lights.rules.yaml").readText()) as Value.Sequence).items.map { it as Value.Mapping }

    // The rules' items, found by their name's slug and their id as [RulesLights] finds them.
    private val lights = object : LightRules {
        override fun light(name: String) = rules.firstOrNull { slugOf(it.textAt("name").orEmpty()) == slugOf(name) && (it["sheds"] != null || it["kindles"] != null) }

        override fun nameOf(id: String) = rules.firstOrNull { it.textAt("id") == id }?.textAt("name")
    }

    private val read = parseEquipmentFromHtml(fixtures.resolve("ember-lights.html").readText(), "ember-lights", lights)

    // The [key] the page's [slug] is drafted with, as JSON, or null where none.
    private fun lit(slug: String, key: String) = (read.single { it.slug == slug }.entry as Value.Mapping)[key]?.let(::jsonText)

    // The [key] the rules write for their [slug], as JSON.
    private fun rulesOf(slug: String, key: String) = rules.single { it.textAt("id") == "ember-rules:item/$slug" }[key]?.let(::jsonText)

    @Test
    fun `gear burning on its own sheds the rules' light where its text prints its feet and hours`() {
        // Given
        val expected = rulesOf("glow-stick", "sheds")

        // When
        val actual = lit("glow-stick", "sheds")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fuel burner sheds the rules' light, fuel kept as their id, where its text names the fuel and the page's fuel prints the hours`() {
        // Given
        val expected = listOf(rulesOf("ember-lamp", "sheds"), rulesOf("beam-lantern", "sheds"))

        // When
        val actual = listOf(lit("ember-lamp", "sheds"), lit("beam-lantern", "sheds"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear whose text prints other hours, other feet, a radius for a cone or no fuel by name sheds nothing`() {
        // Given
        val expected = listOf<String?>(null, null, null, null)

        // When
        val actual = listOf("short-taper", "dim-lamp", "wide-lantern", "dry-lamp").map { lit(it, "sheds") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear whose text prints other dim feet or a second burn time, or that is no gear, sheds nothing`() {
        // Given
        val expected = listOf<String?>(null, null, null)

        // When
        val actual = listOf("faint-lamp", "twin-taper", "glimmer-kit").map { lit(it, "sheds") }

        // Then
        assertEquals(expected, actual)
    }

    // The page bears out the Odd Lamp's feet and hours, but not the key these rules write besides.
    @Test
    fun `gear whose rules' light writes a key the page cannot bear out sheds nothing`() {
        // Given
        val odd = readYamlValue("{ name: Odd Lamp, sheds: { bright: 10, dim: 10, hours: 2, flicker: 3 } }") as Value.Mapping
        val oddRules = object : LightRules {
            override fun light(name: String) = odd.takeIf { name == "Odd Lamp" }

            override fun nameOf(id: String): String? = null
        }
        val expected: Value? = null

        // When
        val actual = (parseEquipmentFromHtml(fixtures.resolve("ember-lights.html").readText(), "ember-lights", oddRules).single { it.slug == "odd-lamp" }.entry as Value.Mapping)["sheds"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear kindles where its text says lighting with it takes a bonus action, and not where it takes longer`() {
        // Given
        val expected = listOf("true", null)

        // When
        val actual = listOf(lit("strike-box", "kindles"), lit("slow-box", "kindles"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear the rules do not name, its fuel among it, is read as it is without them`() {
        // Given
        val expected = listOf("lamp-grease", "plain-rod").map { slug -> parseEquipmentFromHtml(fixtures.resolve("ember-lights.html").readText(), "ember-lights").single { it.slug == slug }.entry.let(::jsonText) }

        // When
        val actual = listOf("lamp-grease", "plain-rod").map { slug -> read.single { it.slug == slug }.entry.let(::jsonText) }

        // Then
        assertEquals(expected, actual)
    }
}
