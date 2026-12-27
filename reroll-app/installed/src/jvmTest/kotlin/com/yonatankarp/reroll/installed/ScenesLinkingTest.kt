package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.library.BookSections
import com.yonatankarp.reroll.yaml.library.SectionIds
import kotlin.test.Test
import kotlin.test.assertEquals

private fun scene(id: String) = Scene.Id(requireNotNull(Slug.parse(id)))

// What a scene links is worked out the first time that scene is asked for, then kept.
class ScenesLinkingTest {
    @Test
    fun `a scene's links are worked out once, the first time it is asked for`() {
        // Given
        val asked = mutableListOf<Scene.Id>()
        val sections = scenesLinking(BookSections { emptyMap() }) { scene ->
            asked += scene
            emptyList()
        }
        val expected = listOf(scene("gate"), scene("hall"))

        // When
        val handed = listOf("gate", "gate", "hall", "gate").map { sections(scene(it)) }

        // Then
        assertEquals(expected to List(4) { emptyList<Any>() }, asked to handed)
    }

    @Test
    fun `nothing is worked out before a scene is asked for`() {
        // Given
        val asked = mutableListOf<Scene.Id>()

        // When
        scenesLinking(BookSections { emptyMap() }) { scene ->
            asked += scene
            emptyList()
        }

        // Then
        assertEquals(emptyList(), asked)
    }

    @Test
    fun `a scene is handed the notes of a part it links whole only once, and those of another part beside it`() {
        // Given
        val record = SectionIds(listOf("0001-gate", "0001-gate#door", "0002-hall"), emptyMap())
        val files = mapOf("0001-gate.md" to "## Gate\n### Door\n", "0002-hall.md" to "## Hall\n")
        val books = BookSections({ _, file -> files[file] }) { mapOf("b" to record) }
        val sections = scenesLinking(books) { listOf("b/0001-gate", "b/0001-gate#door#notes", "b/0002-hall#notes") }
        val expected = listOf(BookSection("b", "0001-gate", "Gate"), BookSection("b", "0002-hall#notes", "Hall"))

        // When
        val actual = sections(scene("gate"))

        // Then
        assertEquals(expected, actual)
    }
}
