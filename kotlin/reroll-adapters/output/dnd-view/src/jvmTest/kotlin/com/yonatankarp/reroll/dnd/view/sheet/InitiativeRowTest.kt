package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The Initiative on the hero's sheet, Hollis Brand's +3, is what the hero adds to the roll, Exhaustion's penalty taken off.

/** The value of the Initiative row in the Combat section of the hero's sheet in [state]. */
private fun initiativeOn(state: DndState): String = THE_VIEW.party(state)
    .first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Combat" }.rows.first { it.label == "Initiative" }.value

class InitiativeRowTest {
    @Test
    fun `the rested hero shows the initiative of the character as built`() {
        // Given
        val expected = "+3"

        // When
        val actual = initiativeOn(HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of exhaustion take 4 off the initiative the sheet shows`() {
        // Given
        val expected = "-1"

        // When
        val actual = initiativeOn(HOLLIS_CHOSEN.withHollis(exhaustion = 2))

        // Then
        assertEquals(expected, actual)
    }
}
