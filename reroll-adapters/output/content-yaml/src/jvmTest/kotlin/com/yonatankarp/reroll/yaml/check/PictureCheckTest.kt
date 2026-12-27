package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// Each scene's art is a picture, and every picture an encounter names is there.
class PictureCheckTest {
    @Test
    fun `a scene whose art is no picture is told`() {
        // Given
        val storage = aStorage {
            tale(private = true, scenes = "- { id: start, text: S, art: assets/road.txt }\n")
            file("$TALE/assets/road.txt")
        }
        val expected = listOf(ofTale("assets/road.txt", "scene start: isn't a picture"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture an encounter names that is not there is told`() {
        // Given
        val storage = aStorage {
            tale(private = true)
            file("$TALE/encounters.yaml", "- { id: assets/map.webp, foes: [tale:foe/x] }\n- { id: assets/road.webp, foes: [tale:foe/x] }\n")
            file("$TALE/assets/road.webp")
        }
        val expected = listOf(ofTale("assets/map.webp", "an encounter names this picture, which isn't there"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }
}
