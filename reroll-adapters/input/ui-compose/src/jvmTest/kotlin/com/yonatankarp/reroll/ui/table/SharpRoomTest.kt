package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals

// How much of the left page a painting fills and stays sharp, by how much it is enlarged in the screen's own pixels:
// the desktop's left page of about 507 by 700, at one pixel to a dp and at two, against the shipped paintings of 1200
// by 672 and the old road's 597 by 334.
class SharpRoomTest {
    @Test
    fun `a painting fills as much of the page as it can while it is enlarged no more than half again either way`() {
        // Given
        val cases = listOf(
            Case("a wide painting at one pixel to a dp fills the page", IntSize(507, 700), IntSize(1200, 672), expected = IntSize(507, 700)),
            Case("the same painting at two pixels to a dp, short of the page's height", IntSize(1014, 1400), IntSize(1200, 672), expected = IntSize(1014, 1008)),
            Case("the same painting at one and a half, short of the page's height", IntSize(761, 1050), IntSize(1200, 672), expected = IntSize(761, 1008)),
            Case("the old road's small painting at one pixel to a dp, short of the page's height", IntSize(507, 700), IntSize(597, 334), expected = IntSize(507, 501)),
            Case("the old road's at two pixels to a dp, short either way", IntSize(1014, 1400), IntSize(597, 334), expected = IntSize(895, 501)),
            Case("enlarged exactly half again in height", IntSize(300, 1500), IntSize(1200, 1000), expected = IntSize(300, 1500)),
            Case("a pixel past half again in height", IntSize(300, 1501), IntSize(1200, 1000), expected = IntSize(300, 1500)),
            Case("enlarged exactly half again in width", IntSize(1500, 300), IntSize(1000, 1200), expected = IntSize(1500, 300)),
            Case("a pixel past half again in width", IntSize(1501, 300), IntSize(1000, 1200), expected = IntSize(1500, 300)),
            Case("made smaller to fill a small page", IntSize(400, 300), IntSize(1200, 672), expected = IntSize(400, 300)),
        )
        val expected = cases.map { it.name to it.expected }

        // When
        val actual = cases.map { it.name to sharpRoom(it.page, it.picture) }

        // Then
        assertEquals(expected, actual)
    }

    private data class Case(val name: String, val page: IntSize, val picture: IntSize, val expected: IntSize)
}
