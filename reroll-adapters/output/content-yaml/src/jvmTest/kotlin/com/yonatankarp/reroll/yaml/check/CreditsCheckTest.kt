package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped plugin credits every picture and sound it holds, and only those, under a licence that lets it ship.
class CreditsCheckTest {
    private val credits = "assets/credits.json"

    @Test
    fun `a sound left out of the credits and a file credited that is not there are told`() {
        // Given
        val storage = aStorage {
            tale()
            file("$TALE/assets/pic.webp")
            file("$TALE/assets/song.ogg")
            credits("pic.webp", "gone.webp")
        }
        val expected = listOf(
            ofTale("assets/song.ogg", "shipped with no entry in $credits"),
            ofTale(credits, "credits assets/gone.webp, which isn't there"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `credits that cannot be read credit nothing`() {
        // Given
        val storage = aStorage {
            tale()
            file("$TALE/assets/pic.webp")
            credits("a/pic.webp")
        }
        val expected = listOf(
            ofTale(credits, "0.file: must be a bare file name"),
            ofTale("assets/pic.webp", "shipped with no entry in $credits"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped plugin with no credits has each picture told`() {
        // Given
        val storage = aStorage {
            tale()
            file("$TALE/assets/pic.webp")
        }
        val expected = listOf(ofTale("assets/pic.webp", "shipped with no entry in $credits"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that does not ship need not credit its pictures`() {
        // Given
        val storage = aStorage {
            tale(private = true)
            file("$TALE/assets/pic.webp")
        }
        val expected = emptyList<Any>()

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a credit under a licence that does not let the file ship is told`() {
        // Given
        val storage = aStorage {
            tale()
            file("$TALE/assets/pic.webp")
            file("$TALE/$credits", "[" + credit("pic.webp").replace("CC0-1.0", "All rights reserved") + "]")
        }
        val expected = listOf(
            ofTale(credits, "0.licence: must be one of CC0-1.0, CC-BY-3.0, CC-BY-4.0, PD"),
            ofTale("assets/pic.webp", "shipped with no entry in $credits"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }
}
