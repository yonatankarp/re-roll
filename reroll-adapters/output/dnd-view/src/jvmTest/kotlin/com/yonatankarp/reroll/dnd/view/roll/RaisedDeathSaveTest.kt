package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Death Saving Throw whose 18 counts as a 20, as a survivor's does: told with both faces in its line and the journal,
// the die on the table showing the 18 it came to rest on.

/** Hollis Brand's d20 showing 18 and counting as a 20, [total] in all. */
private fun anEighteenCountingAsTwenty(total: Int) = DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.TWENTY, total, natural = natural(18))

class RaisedDeathSaveTest {
    @Test
    fun `the line tells the face rolled and the one it counts as`() {
        // Given
        val expected = "Hollis Brand rolls a death saving throw: rolled 18 (counts as 20)."

        // When
        val actual = told(anEighteenCountingAsTwenty(total = 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal tells both faces, and what was added to the one that counts`() {
        // Given
        val expected = listOf("18 (counts as 20)", "18 (counts as 20) + 3 = 23", "18 (counts as 20) − 2 = 18")

        // When
        val actual = listOf(20, 23, 18).map { shown(anEighteenCountingAsTwenty(it))?.math }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the die shows the 18 it came to rest on, with what was added to the 20 beside it`() {
        // Given
        val expected = Roll.Kept(20, 18) to 3

        // When
        val actual = shown(anEighteenCountingAsTwenty(total = 23))?.let { it.kept to it.bonus }

        // Then
        assertEquals(expected, actual)
    }
}
