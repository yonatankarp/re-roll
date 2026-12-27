package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// A roll reported for the log changes nothing; a check's succeeds at its DC, an attack roll's when it hits.

private fun aCheckReported(actor: ActorId = HERO, total: Int = 12) =
    DndEvent.RollReported(actor, face(9), total, DndEvent.RollReported.Against.Check(Dc.of(12)))

private fun anAttackReported(total: Int, outcome: AttackOutcome) =
    DndEvent.RollReported(HERO, face(9), total, DndEvent.RollReported.Against.Attack(FOE, 15, outcome))

class RollReportedTest {
    @Test
    fun `a roll reported leaves the state as it was, its gold and difficulty too`() {
        // Given
        val expected = DndState(listOf(hero(), foe()), Coins.of(250), Difficulty.Hard)

        // When
        val actual = expected.after(aCheckReported())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll reported for a creature not in the state still changes nothing`() {
        // Given
        val expected = DndState(listOf(hero()))

        // When
        val actual = expected.after(aCheckReported(ActorId("stranger")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check succeeds at its difficulty class and above`() {
        // Given
        val totals = listOf(Int.MIN_VALUE, 11, 12, 13)
        val expected = listOf(false, false, true, true)

        // When
        val actual = totals.map { aCheckReported(total = it).success }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll that hits succeeds whatever its total`() {
        // Given
        val hit = anAttackReported(total = 3, AttackOutcome.Hit(critical = false))

        // When
        val actual = hit.success

        // Then
        assertTrue(actual)
    }

    @Test
    fun `an attack roll that misses fails whatever its total`() {
        // Given
        val miss = anAttackReported(total = 30, AttackOutcome.Miss)

        // When
        val actual = miss.success

        // Then
        assertFalse(actual)
    }
}
