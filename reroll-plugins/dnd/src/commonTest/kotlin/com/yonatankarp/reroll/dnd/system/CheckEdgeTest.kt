package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.conditionFrom
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What the fighter's conditions and Exhaustion do to its check to spot the ambush (+3, DC 12). On seed check-0 the
// first d20 shows 19 and the second 2; every expected roll is what the seed named gives.

private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

private fun theFighter(vararg conditions: Condition, exhaustion: Int = 0): DndState = aRunAs(SRD_FIGHTER).withPlayer {
    it.copy(effects = conditions.map(::conditionFrom), exhaustion = Actor.Exhaustion.of(exhaustion))
}

class CheckEdgeTest {
    @Test
    fun `a poisoned character rolls two d20s and keeps the lower`() {
        // Given
        val poisoned = theFighter(Condition.Poisoned)
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 2, total = 5, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(poisoned, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frightened character rolls two d20s and keeps the lower`() {
        // Given
        val frightened = theFighter(Condition.Frightened)
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 2, total = 5, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(frightened, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `poisoned and frightened at once still rolls only two d20s`() {
        // Given
        val both = theFighter(Condition.Poisoned, Condition.Frightened)
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 2, total = 5, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(both, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lower d20 counts when it is rolled first too`() {
        // Given
        val poisoned = theFighter(Condition.Poisoned)
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 4, total = 7, setAside = 15), GM_OPPORTUNITY), listOf(d20(4), d20(15)))

        // When
        val actual = checkedOn(poisoned, PERCEPTION_TO_SPOT_THE_AMBUSH, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed character rolls no d4 for a check`() {
        // Given
        val blessed = aRunAs(SRD_FIGHTER).withPlayer { it.copy(effects = blessedBy(ALLY)) }
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 19, total = 22)), listOf(d20(19)))

        // When
        val actual = checkedOn(blessed, PERCEPTION_TO_SPOT_THE_AMBUSH, 19, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone character rolls its check as usual`() {
        // Given
        val prone = theFighter(Condition.Prone)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 19, total = 22)), listOf(d20(19)))

        // When
        val actual = checked(prone, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded character rolls its check as usual`() {
        // Given
        val blinded = theFighter(Condition.Blinded)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 19, total = 22)), listOf(d20(19)))

        // When
        val actual = checked(blinded, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level of exhaustion takes 2 off the check`() {
        // Given
        val tired = theFighter(exhaustion = 1)
        val expected = Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 6, total = 7), GM_OPPORTUNITY), listOf(d20(6)))

        // When
        val actual = checked(tired, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of exhaustion take 4 off the check`() {
        // Given
        val tired = theFighter(exhaustion = 2)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 19, total = 18)), listOf(d20(19)))

        // When
        val actual = checked(tired, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `five levels of exhaustion can leave a total below nothing`() {
        // Given
        val spent = theFighter(exhaustion = 5)
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 6, total = -1), GM_OPPORTUNITY), listOf(d20(6)))

        // When
        val actual = checked(spent, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned and exhausted character keeps the lower d20 and takes 2 off it`() {
        // Given
        val poorly = theFighter(Condition.Poisoned, exhaustion = 1)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 12, total = 13, setAside = 19)), listOf(d20(19), d20(12)))

        // When
        val actual = checked(poorly, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-1")

        // Then
        assertEquals(expected, actual)
    }
}
