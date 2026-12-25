package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.unit.Dp
import kotlin.test.Test
import kotlin.test.assertEquals

class RhythmTest {
    @Test
    fun `every space between things is a step of the book's rhythm`() {
        // Given
        val expected = emptyList<Dp>()

        // When
        val actual = Sizes.spaces.filterNot { it in Sizes.rhythm }

        // Then
        assertEquals(expected, actual)
    }
}
