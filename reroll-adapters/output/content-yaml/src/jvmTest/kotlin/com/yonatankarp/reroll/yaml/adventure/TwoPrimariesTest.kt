package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

// Of two primary pictures of one class and species, the first written is shown.
class TwoPrimariesTest {
    @Test
    fun `of two primaries of the hero's class and species the first written is shown`() {
        // Given
        val index = """[
            {"file": "first.webp", "classes": ["a:class/fighter"], "species": ["a:species/dwarf"], "primary": true},
            {"file": "second.webp", "classes": ["a:class/fighter"], "species": ["a:species/dwarf"], "primary": true}
        ]"""
        val files = mapOf("foes/a.yaml" to "- { id: a:foe/ghost, name: Ghost, menace: 1 }\n")
        val content = anAdventure(files) { file("plugins/assets/tome/index.json", index) }.read() as Content.Read
        val expected = "plugins/assets/tome/first.webp"

        // When
        val actual = content.classPictures.of(requireNotNull(ContentId.parse("a:class/fighter")), ContentId.parse("a:species/dwarf"))?.path?.value

        // Then
        assertEquals(expected, actual)
    }
}
