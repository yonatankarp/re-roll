package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A class picture the book's index lists but does not hold is told like any other (d6 loads no class, so the class it
// shows is told apart, as a hero of nothing).
class ClassArtMissingTest {
    @Test
    fun `a class picture not beside the index is told`() {
        // Given
        val storage = aStorage {
            tale()
            file("main/assets/tome/index.json", """[{ "file": "gone.webp", "classes": ["x:class/fighter"], "primary": true }]""")
        }
        val expected = listOf(Issue("tome", "main/assets/tome/index.json", "gone.webp: no such file beside the index"))

        // When
        val actual = storage.checked().findings.filterIsInstance<PackFinding.BookIndexPictureMissing>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }
}
