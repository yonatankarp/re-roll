package com.yonatankarp.reroll.story.scene

import kotlin.test.Test
import kotlin.test.assertEquals

// Verdicts are SlugSchema's (engine/story/adventure.ts), from the "slug" rows of oracle-story.ts.
class SlugTest {
    @Test
    fun `reads lowercase words with dashes`() {
        // Given
        val slugs = listOf("a", "0", "road", "safe-road", "a--b", "a-", "9lives", "0-0", "007", "zebra", "fizz", "k9")
        val expected = slugs.associateWith<String, String?> { it }

        // When
        val actual = slugs.associateWith { Slug.parse(it)?.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `refuses anything else`() {
        // Given
        val refused = listOf(
            "", "-a", "-", "Road", "roAd", "ROAD", "road ", " road", "ro ad", "road\n", "\nroad", "ro_ad", "ro.ad",
            "ro/ad", "ro:ad", "é", "roadé", "١",
        )
        val expected = refused.associateWith<String, Slug?> { null }

        // When
        val actual = refused.associateWith(Slug::parse)

        // Then
        assertEquals(expected, actual)
    }
}
