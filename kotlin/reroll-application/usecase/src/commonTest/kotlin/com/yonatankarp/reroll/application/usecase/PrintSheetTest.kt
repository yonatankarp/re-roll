package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.PrintShop
import com.yonatankarp.reroll.application.fixtures.aHerosSheet
import kotlin.test.Test
import kotlin.test.assertEquals

// The player prints a sheet of the party from the run they play.
class PrintSheetTest {
    @Test
    fun `the sheet asked for goes on paper naming the adventure it was printed from`() {
        // Given
        val printer = PrintShop()
        val sheet = aHerosSheet("Wren")
        val expected = listOf(sheet to "Ambush on the Old Road")

        // When
        PrintSheetService(printer)(sheet, "Ambush on the Old Road")
        val actual = printer.printed

        // Then
        assertEquals(expected, actual)
    }
}
