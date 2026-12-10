package com.yonatankarp.reroll.desktop

import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// What the installers carry beside the game: the third-party notices, whose licences ask to go with it.
class BundledNoticesTest {
    @Test
    fun `the installers carry the repository's third-party notices as they stand`() {
        // Given
        val expected = repository.resolve(NOTICES).readText()

        // When
        val actual = bundled.resolve(NOTICES).readText()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val NOTICES = "THIRD_PARTY_NOTICES.md"
    }
}
