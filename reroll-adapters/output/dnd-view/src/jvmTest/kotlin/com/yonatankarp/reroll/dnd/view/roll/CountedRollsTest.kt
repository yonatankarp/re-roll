package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A check whose d20 counts as more than it shows, as Reliable Talent makes a 4 a 10: the journal tells the face shown,
// the face it counts as, and only what was truly added, and the die on the table keeps the face it shows, with no sum.

/** What the journal tells of Hollis Brand's Stealth check showing a 4 that counts as 10, totalling [total]. */
private fun aRaisedFour(total: Int): Roll? = THE_VIEW.roll(
    DndEvent.RollReported(
        ActorId.PLAYER, D20Face.of(4), total, Against.Check(Dc.of(15), Against.Check.Made.WithSkill(Skill.Stealth)),
        counted = D20Face.of(10),
    ),
    THE_ROADSIDE,
)

class CountedRollsTest {
    @Test
    fun `a 4 that counts as 10 is summed from the 10`() {
        // Given
        val expected = "4 (counts as 10) + 7 = 17"

        // When
        val actual = aRaisedFour(total = 17)?.math

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 4 that counts as 10 with a penalty shows what was taken from the 10`() {
        // Given
        val expected = "4 (counts as 10) − 1 = 9"

        // When
        val actual = aRaisedFour(total = 9)?.math

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 4 that counts as 10 with nothing added is told alone`() {
        // Given
        val expected = "4 (counts as 10)"

        // When
        val actual = aRaisedFour(total = 10)?.math

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raised roll is thrown with no sum beside the die, which would be summed from the 4`() {
        // Given
        val expected: Pair<Int?, Int?> = null to null

        // When
        val actual = aRaisedFour(total = 17).let { it?.bonus to it?.total }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the die of a raised roll keeps the face it shows`() {
        // Given
        val expected = Roll.Kept(20, 4)

        // When
        val actual = aRaisedFour(total = 17)?.kept

        // Then
        assertEquals(expected, actual)
    }
}
