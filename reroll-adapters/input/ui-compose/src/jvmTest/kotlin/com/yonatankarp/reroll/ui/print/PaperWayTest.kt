package com.yonatankarp.reroll.ui.print

import kotlin.test.Test
import kotlin.test.assertEquals

// What the button that puts a hero's sheet on paper is read out as, on a desktop and on a phone.
class PaperWayTest {
    @Test
    fun `a desktop's button names the hero whose sheet it prints or saves`() {
        // Given
        val expected = "Print or save Ash's sheet as a PDF"

        // When
        val actual = PaperWay.PrintOrSave.description("Ash")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a phone's button names the hero whose sheet it shares or prints`() {
        // Given
        val expected = "Share or print Corin Vale's sheet"

        // When
        val actual = PaperWay.ShareOrPrint.description("Corin Vale")

        // Then
        assertEquals(expected, actual)
    }
}
