package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a painting cut to fill the left page stays sharp, by how much it is enlarged in the screen's own pixels: the
// desktop's left page of about 507 by 700, at one pixel to a dp and at two, against the shipped paintings of 1200 by
// 672 and the old road's 597 by 334.
class FillsSharplyTest {
    @Test
    fun `a painting fills the page while it is enlarged no more than half again`() {
        // Given
        val cases = listOf(
            Case("a wide painting at one pixel to a dp", IntSize(507, 700), IntSize(1200, 672), expected = true),
            Case("the same painting at two pixels to a dp", IntSize(1014, 1400), IntSize(1200, 672), expected = false),
            Case("the same painting at one and a half", IntSize(761, 1050), IntSize(1200, 672), expected = false),
            Case("the old road's small painting at one pixel to a dp", IntSize(507, 700), IntSize(597, 334), expected = false),
            Case("enlarged exactly half again in height", IntSize(300, 1500), IntSize(1200, 1000), expected = true),
            Case("enlarged a pixel past half again in height", IntSize(300, 1501), IntSize(1200, 1000), expected = false),
            Case("enlarged exactly half again in width", IntSize(1500, 300), IntSize(1000, 1200), expected = true),
            Case("enlarged a pixel past half again in width", IntSize(1501, 300), IntSize(1000, 1200), expected = false),
            Case("made smaller to fill a small page", IntSize(400, 300), IntSize(1200, 672), expected = true),
        )
        val expected = cases.map { it.name to it.expected }

        // When
        val actual = cases.map { it.name to fillsSharply(it.page, it.picture) }

        // Then
        assertEquals(expected, actual)
    }

    private data class Case(val name: String, val page: IntSize, val picture: IntSize, val expected: Boolean)
}
