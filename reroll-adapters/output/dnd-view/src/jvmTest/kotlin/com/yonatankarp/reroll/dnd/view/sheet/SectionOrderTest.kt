package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a sheet puts its abilities: on their shields right under the combat numbers, at the sheet's head.

class SectionOrderTest {
    @Test
    fun `the abilities come right after the combat numbers, at the head of the sheet`() {
        // Given
        val expected = listOf("Combat", "Abilities")

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN).first().sections.take(2).map { it.title }

        // Then
        assertEquals(expected, actual)
    }
}
