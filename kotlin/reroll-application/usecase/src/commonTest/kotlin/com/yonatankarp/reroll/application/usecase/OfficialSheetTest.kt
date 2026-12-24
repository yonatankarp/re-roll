package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.FormDrawer
import com.yonatankarp.reroll.application.fixtures.aHerosSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The player keeps a copy of the rule system's own sheet in their content folder, or does not, and fills it.
class OfficialSheetTest {
    @Test
    fun `the official sheet is found where the player keeps a copy of it`() {
        // Given
        val folder = FormDrawer(kept = true)

        // When
        val actual = FindOfficialSheetService(folder)()

        // Then
        assertTrue(actual)
    }

    @Test
    fun `the official sheet is not found where the player keeps no copy of it`() {
        // Given
        val folder = FormDrawer(kept = false)

        // When
        val actual = FindOfficialSheetService(folder)()

        // Then
        assertFalse(actual)
    }

    @Test
    fun `the official sheet is filled from the sheet asked for`() {
        // Given
        val folder = FormDrawer()
        val sheet = aHerosSheet("Wren")
        val expected = listOf(sheet)

        // When
        FillOfficialSheetService(folder)(sheet)
        val actual = folder.filled

        // Then
        assertEquals(expected, actual)
    }
}
