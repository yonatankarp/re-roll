package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.DieRolled.What
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Hit Die rolled at the roadside, on a Short Rest or a rolled level, as the journal lists it and the table throws it:
// the hero's own thrown, an ally's only listed, each with its die of its sides, what was added and the total.

private fun aHitDie(actor: ActorId, sides: Int, face: Int, bonus: Int) =
    DndEvent.DieRolled(actor, What.HitDie, sides, face, bonus, face + bonus)

class HitDieRollsTest {
    @Test
    fun `hollis's hit die is thrown as the hero's, its die of its sides leading the sum`() {
        // Given
        val expected = Roll(
            "Hollis Brand", "Hit Die", "7 + 2 = 9", Roll.Outcome.None, Roll.Kept(10, 7), mine = true, bonus = 2,
            said = "Hollis Brand rolls the Hit Die.",
        )

        // When
        val actual = THE_VIEW.roll(aHitDie(ActorId.PLAYER, 10, 7, 2), THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally's hit die is listed but not thrown as the hero's`() {
        // Given
        val expected = false

        // When
        val actual = THE_VIEW.roll(aHitDie(ALLY, 8, 3, 1), THE_ROADSIDE)?.mine

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each die from a d6 to a d12 lands on its face`() {
        // Given
        val expected = listOf(Roll.Kept(6, 6), Roll.Kept(8, 1), Roll.Kept(10, 5), Roll.Kept(12, 12))

        // When
        val actual = listOf(6 to 6, 8 to 1, 10 to 5, 12 to 12).map { (sides, face) ->
            THE_VIEW.roll(aHitDie(ActorId.PLAYER, sides, face, 0), THE_ROADSIDE)?.kept
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die's sum shows what was added, taken away, or the die alone`() {
        // Given
        val expected = listOf("4 + 3 = 7", "4 − 1 = 3", "4")

        // When
        val actual = listOf(3, -1, 0).map { THE_VIEW.roll(aHitDie(ActorId.PLAYER, 8, 4, it), THE_ROADSIDE)?.math }

        // Then
        assertEquals(expected, actual)
    }
}
