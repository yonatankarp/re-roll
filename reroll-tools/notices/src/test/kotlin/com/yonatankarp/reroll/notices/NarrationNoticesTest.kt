package com.yonatankarp.reroll.notices

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Each recorded clip is credited to the model its narration index records for it.
class NarrationNoticesTest {
    private val clip = "plugins/adventures/tale/narration/af_heart/a1.ogg"

    @Test
    fun `a clip its index does not list is refused`() {
        // Given
        val repository = aRepositoryNarrated("  af_heart/b2.ogg: {scene: a, voice: af_heart, seconds: 1, model: Kokoro-82M}\n")
        val expected = "$clip is not listed with its model in its index.yaml"

        // When
        val actual = assertFailsWith<IllegalStateException> { thirdPartyNotices(repository) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clip its index lists with no model is refused`() {
        // Given
        val repository = aRepositoryNarrated("  af_heart/a1.ogg: {scene: a, voice: af_heart, seconds: 1}\n")
        val expected = "$clip is not listed with its model in its index.yaml"

        // When
        val actual = assertFailsWith<IllegalStateException> { thirdPartyNotices(repository) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clip read by a model the notices do not credit is refused`() {
        // Given
        val repository = aRepositoryNarrated("  af_heart/a1.ogg: {scene: a, voice: af_heart, seconds: 1, model: Elder-1}\n")
        val expected = "$clip was read by Elder-1, a model the notices do not credit"

        // When
        val actual = assertFailsWith<IllegalStateException> { thirdPartyNotices(repository) }.message

        // Then
        assertEquals(expected, actual)
    }
}
