package com.yonatankarp.reroll.kernel.content

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ContentIdTest {
    @Test
    fun `splits an id into plugin kind and name`() {
        // Given
        val expected = Triple("phb.2024", "monster-family", "goblin-warrior-2")

        // When
        val actual = ContentId.parse("phb.2024:monster-family/goblin-warrior-2")
            ?.let { Triple(it.plugin.value, it.kind, it.name) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `prints back the text it was parsed from`() {
        // Given
        val texts = listOf("srd52:spell/fire-bolt", "0a.b-c:x/9")
        val expected = texts.associateWith { it }

        // When
        val actual = texts.associateWith { ContentId.parse(it).toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rejects text that is not plugin kind name`() {
        // Given
        val malformed = listOf(
            "", "srd52", "srd52:monster", "srd52:monster/", "srd52:/goblin", ":monster/goblin",
            "SRD52:monster/goblin", "srd52:Monster/goblin", "srd52:monster/Goblin",
            "srd52:1kind/goblin", "srd52:monster/-goblin", "-srd52:monster/goblin",
            "srd52:monster/gob/lin", "srd52:mon:ster/goblin", "srd52:monster/gob lin",
            "srd52:monster/goblin\n", " srd52:monster/goblin", "srd52:monster/gob.lin",
        )
        val expected = malformed.associateWith<String, ContentId?> { null }

        // When
        val actual = malformed.associateWith(ContentId::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cannot be built around the parser with a bad kind or name`() {
        // Given
        val plugin = PluginId.of("srd52")
        val expected = mapOf(
            ("Monster" to "goblin") to "Not a content kind: Monster",
            ("monster" to "gob/lin") to "Not a content name: gob/lin",
        )

        // When
        val actual = expected.keys.associateWith { (kind, name) ->
            assertFailsWith<IllegalArgumentException> { ContentId(plugin, kind, name) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
