package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.library.BookSections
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
}
