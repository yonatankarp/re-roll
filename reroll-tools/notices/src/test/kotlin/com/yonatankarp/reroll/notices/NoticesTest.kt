package com.yonatankarp.reroll.notices

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The third-party notices written from what a repository ships.
class NoticesTest {
    @Test
    fun `the notices list every credit and each licence text with the works that carry it`() {
        // Given
        val repository = aRepositoryWithCreditsAndLicences()
        val expected = noticesOf("credits-and-licences.md") to 4

        // When
        val notices = thirdPartyNotices(repository)
        val actual = notices.text to notices.licenceTexts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence text two works carry is printed once naming both`() {
        // Given
        val repository = aRepositoryWithASharedLicence()
        val expected = noticesOf("a-shared-licence.md") to 2

        // When
        val notices = thirdPartyNotices(repository)
        val actual = notices.text to notices.licenceTexts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a work licensed Apache-2_0 whose licence text is not the Apache License's fails the notices`() {
        // Given
        val repository = aRepository { apacheText("Some other licence\n") }
        val expected = "Kokoro-82M is licensed Apache-2.0 but carries no Apache License 2.0 text"

        // When
        val actual = assertFailsWith<IllegalStateException> { thirdPartyNotices(repository) }.message

        // Then
        assertEquals(expected, actual)
    }
}
