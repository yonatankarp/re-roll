package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A background names its tool by the tool's name, found among the content's tools in any case, with or without its
// apostrophes and the words in brackets after it.
class BackgroundToolsTest {
    private fun toolOf(tool: String): ContentId? {
        val background = "{ id: 'a:background/b', name: B, abilities: [str, dex, con], skills: [], tool: \"$tool\" }"
        return rulebookWith(mapOf("backgrounds/b.yaml" to fileOf(background))).background(id("a:background/b"))?.tool
    }

    @Test
    fun `a tool is found by its name in another case and without its apostrophe`() {
        // Given
        val expected = id("srd52:item/thieves-tools")

        // When
        val actual = toolOf("thieves tools")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool is found by its name with words in brackets after it`() {
        // Given
        val expected = id("srd52:item/gaming-set")

        // When
        val actual = toolOf("Gaming Set (Dice)")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that is no tool is not a background's tool`() {
        // Given
        val expected: ContentId? = null

        // When
        val actual = toolOf("Longsword")

        // Then
        assertEquals(expected, actual)
    }
}
