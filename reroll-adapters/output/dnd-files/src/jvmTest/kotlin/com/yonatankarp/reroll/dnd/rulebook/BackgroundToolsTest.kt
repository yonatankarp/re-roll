package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A background names its tool by the tool's id; a tool written as a name, as a kind to choose one of, gives none.
class BackgroundToolsTest {
    private fun toolOf(tool: String): ContentId? {
        val background = "{ id: 'a:background/b', name: B, abilities: [str, dex, con], skills: [], tool: \"$tool\" }"
        return rulebookWith(mapOf("backgrounds/b.yaml" to fileOf(background))).background(id("a:background/b"))?.tool
    }

    @Test
    fun `a tool is found by its id`() {
        // Given
        val expected = id("srd52:item/thieves-tools")

        // When
        val actual = toolOf("srd52:item/thieves-tools")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool written by its name gives none`() {
        // Given
        val expected: ContentId? = null

        // When
        val actual = toolOf("Thieves' Tools")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that is no tool is not a background's tool`() {
        // Given
        val expected: ContentId? = null

        // When
        val actual = toolOf("srd52:item/longsword")

        // Then
        assertEquals(expected, actual)
    }
}
