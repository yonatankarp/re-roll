package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis plays the SRD's Human Fighter: a d10 Hit Die and Constitution 15 give him 12 Hit Points at level 1.
class SheetHealthTest {
    @Test
    fun `a hurt hero's sheet tells the hit points they have left of their maximum`() {
        // Given
        val expected = Sheet.Health(5, 12)

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN.withHollis(hp = 5)).single().health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with more hit points than their maximum is told to have all of them`() {
        // Given
        val expected = Sheet.Health(12, 12)

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN.withHollis(hp = 20)).single().health

        // Then
        assertEquals(expected, actual)
    }
}
