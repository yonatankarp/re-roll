package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Storage
import kotlin.test.Test
import kotlin.test.assertEquals

// The credit a run's plugins ask to be given, handed to its table with its content. The tale requires the book zed,
// and the manifest of each asks to be credited; the tale credits the pictures it holds as a test writes them.
class PluginCreditsTest {
    private val tale = PluginId.of("tale")

    private fun aTaleOfZed(talesCredits: String) = aTale {
        manifest("main/rules/zed", attribution = ZEDS_ATTRIBUTION)
        manifest("main/adventures/tale", requires = listOf("zed" to "^1"), attribution = TALES_ATTRIBUTION)
        file("main/adventures/tale/assets/credits.json", talesCredits)
    }

    private fun Storage.credits(): List<String> {
        val tables = Tables()
        source("main", tables = tables).open(tale)
        return tables.contents.single().credits
    }

    @Test
    fun `each plugin's attribution comes before the credits of its pictures in the order the plugins load`() {
        // Given
        val storage = aTaleOfZed(
            creditsOf(aCredit("map.webp", "The Lantern Map", "Ada Quill", "PD"), aCredit("road.webp", "A Road at Dusk", "Ben Hollow", "PD")),
        )
        val expected = listOf(
            ZEDS_ATTRIBUTION,
            TALES_ATTRIBUTION,
            "“The Lantern Map” by Ada Quill (public domain), https://example.org/map.webp",
            "“A Road at Dusk” by Ben Hollow (public domain), https://example.org/road.webp",
        )

        // When
        val actual = storage.credits()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's licence is told after its attribution and before its pictures`() {
        // Given
        val storage = aTale {
            manifest("main/rules/zed", attribution = ZEDS_ATTRIBUTION)
            manifest("main/adventures/tale", requires = listOf("zed" to "^1"), attribution = TALES_ATTRIBUTION, licence = "MIT OR Apache-2.0")
            file("main/adventures/tale/assets/credits.json", creditsOf(aCredit("map.webp", "The Lantern Map", "Ada Quill", "PD")))
        }
        val expected = listOf(
            ZEDS_ATTRIBUTION,
            TALES_ATTRIBUTION,
            "This adventure is licensed under MIT OR Apache-2.0. Its art and sounds keep their own licences.",
            "“The Lantern Map” by Ada Quill (public domain), https://example.org/map.webp",
        )

        // When
        val actual = storage.credits()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each licence is told in words and what was changed follows the source`() {
        // Given
        val credited = listOf(
            aCredit("a.webp", "Dawn", "Cy Fenn", "CC0-1.0", changes = "cropped") to
                "“Dawn” by Cy Fenn (CC0 1.0), https://example.org/a.webp; cropped",
            aCredit("b.webp", "Noon", "Cy Fenn", "CC-BY-3.0") to "“Noon” by Cy Fenn (CC BY 3.0), https://example.org/b.webp",
            aCredit("c.webp", "Dusk", "Cy Fenn", "CC-BY-4.0") to "“Dusk” by Cy Fenn (CC BY 4.0), https://example.org/c.webp",
            aCredit("d.webp", "Night", "Cy Fenn", "PD") to "“Night” by Cy Fenn (public domain), https://example.org/d.webp",
        )
        val storage = aTaleOfZed(creditsOf(*credited.map { it.first }.toTypedArray()))
        val expected = listOf(ZEDS_ATTRIBUTION, TALES_ATTRIBUTION) + credited.map { it.second }

        // When
        val actual = storage.credits()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `credits that break the rules give no lines, a good credit beside a bad one none either`() {
        // Given
        val storage = aTaleOfZed(
            creditsOf(aCredit("road.webp", "A Road at Dusk", "Ben Hollow", "PD"), aCredit("map.webp", "The Lantern Map", "Ada Quill", "CC-BY-SA-4.0")),
        )
        val expected = listOf(ZEDS_ATTRIBUTION, TALES_ATTRIBUTION)

        // When
        val actual = storage.credits()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `credits that cannot be read at all give no lines and leave the attributions`() {
        // Given
        val storage = aTaleOfZed("[{ \"file\": ")
        val expected = listOf(ZEDS_ATTRIBUTION, TALES_ATTRIBUTION)

        // When
        val actual = storage.credits()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val ZEDS_ATTRIBUTION = "Zed draws on the Lantern Codex by Imaginary Press, under CC BY 4.0."
        const val TALES_ATTRIBUTION = "The tale is told by the Moth Circle."

        fun aCredit(file: String, title: String, author: String, licence: String, changes: String? = null): String =
            "{ \"file\": \"$file\", \"title\": \"$title\", \"author\": \"$author\", \"source\": \"https://example.org/$file\", " +
                "\"licence\": \"$licence\"${changes?.let { ", \"changes\": \"$it\"" }.orEmpty()} }"

        fun creditsOf(vararg credits: String): String = credits.joinToString(",\n", "[\n", "\n]\n")
    }
}
