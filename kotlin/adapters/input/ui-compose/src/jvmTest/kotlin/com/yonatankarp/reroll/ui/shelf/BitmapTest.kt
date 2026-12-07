package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.ui.fixtures.JAMMED_COVER
import com.yonatankarp.reroll.ui.fixtures.theGallery
import kotlin.test.Test
import kotlin.test.assertEquals

class BitmapTest {
    @Test
    fun `a cover whose reading fails is no picture to draw`() {
        // Given
        val expected = null

        // When
        val actual = theGallery().bitmap(JAMMED_COVER)

        // Then
        assertEquals(expected, actual)
    }
}
