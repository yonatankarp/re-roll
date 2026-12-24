package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// As a fight underwater ends, each living party member can breathe again and loses the levels of Exhaustion it gained
// suffocating, and no others; a monster the party runs from is kept without them. The party runs from the fight to end
// it.

private val PLAYER = ActorId.PLAYER

private fun DndState.exhaustionAsTheFightEnds(): List<DndEvent> =
    fled(this, WATER_RULEBOOK).mapNotNull { (it as? Occurrence.Own)?.event }.filterIsInstance<DndEvent.ExhaustionChanged>()

private fun DndState.retreatKept(): Retreat =
    fled(this, WATER_RULEBOOK).mapNotNull { (it as? Occurrence.Own)?.event }.filterIsInstance<DndEvent.Retreated>().single().retreat

private fun suffocated(times: Int, holder: ActorId) = List(times) { suffocatedOnce(holder) }

class BreathingAgainTest {
    @Test
    fun `the fighter loses the levels of exhaustion it gained suffocating as the fight ends`() {
        // Given
        val fighter = thePlayerAs(aFighterOfConstitution(10), effects = suffocated(2, PLAYER), exhaustion = 3)
        val fight = anUnderwaterArena(fighter to Square(5, 5), aGoblinMadeUp(GILLED_GOBLIN) to Square(5, 6))
        val expected = listOf(DndEvent.ExhaustionChanged(PLAYER, -2))

        // When
        val actual = fight.exhaustionAsTheFightEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter whose exhaustion was eased loses no more levels than it has`() {
        // Given
        val fighter = thePlayerAs(aFighterOfConstitution(10), effects = suffocated(2, PLAYER), exhaustion = 1)
        val fight = anUnderwaterArena(fighter to Square(5, 5), aGoblinMadeUp(GILLED_GOBLIN) to Square(5, 6))
        val expected = listOf(DndEvent.ExhaustionChanged(PLAYER, -1))

        // When
        val actual = fight.exhaustionAsTheFightEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead ally gets no levels back`() {
        // Given
        val dead = fighter(ALLY, hp = 0, failures = 3, effects = suffocated(1, ALLY), exhaustion = 1)
        val fight = anUnderwaterArena(
            thePlayerAs(aFighterOfConstitution(10)) to Square(5, 5), dead to Square(4, 5), aGoblinMadeUp(GILLED_GOBLIN) to Square(5, 6),
        )
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.exhaustionAsTheFightEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin leaving with the fight gets no levels back`() {
        // Given
        val goblin = aGoblinMadeUp(GILLED_GOBLIN, effects = suffocated(1, GOBLIN), exhaustion = 1)
        val fight = anUnderwaterArena(thePlayerAs(aFighterOfConstitution(10)) to Square(5, 5), goblin to Square(5, 6))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.exhaustionAsTheFightEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the party runs from is kept with the levels of exhaustion it gained suffocating taken off`() {
        // Given: the goblin suffocated twice and was exhausted once before
        val goblin = aGoblinMadeUp(GILLED_GOBLIN, effects = suffocated(2, GOBLIN), exhaustion = 3)
        val fight = anUnderwaterArena(thePlayerAs(aFighterOfConstitution(10)) to Square(5, 5), goblin to Square(5, 6))
        val expected = 1

        // When
        val actual = fight.retreatKept().standing.getValue(GOBLIN).exhaustion.levels

        // Then
        assertEquals(expected, actual)
    }
}
