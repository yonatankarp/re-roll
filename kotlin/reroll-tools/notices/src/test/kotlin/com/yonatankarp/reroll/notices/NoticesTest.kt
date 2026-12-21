package com.yonatankarp.reroll.notices

import kotlin.test.Test
import kotlin.test.assertEquals

// The third-party notices written from what a repository ships.
class NoticesTest {
    @Test
    fun `the notices list every credit and each licence text with the works that carry it`() {
        // Given
        val repository = aRepositoryWithCreditsAndLicences()
        val expected = noticesOf("credits-and-licences.md") to 3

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
        val expected = noticesOf("a-shared-licence.md") to 1

        // When
        val notices = thirdPartyNotices(repository)
        val actual = notices.text to notices.licenceTexts

        // Then
        assertEquals(expected, actual)
    }
}
