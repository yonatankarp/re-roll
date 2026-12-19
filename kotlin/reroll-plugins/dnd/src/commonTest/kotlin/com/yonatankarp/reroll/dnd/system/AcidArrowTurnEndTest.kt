package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Acid Arrow's acid as the goblin's turn ends: its dice dealt, the acid gone, and the turn's end goes on after a look at
// the fight; nothing as anyone else's turn ends, and nothing in the rest of the turn's end that follows the acid. The
// wizard on 5,9, the goblin with the acid on 5,1, another on 9,1.

private val ACID_ENDED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, ACID_BURNING, null))

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

/**
 * The goblin (a goblin warrior unless [statBlock] says otherwise) with [effects] on it and [hp] Hit Points, the other
 * goblin unless it is [alone], and the wizard, on [whose] turn.
 */
private fun theBurningGoblin(
    effects: List<ActiveEffect> = listOf(acidFrom()),
    hp: Int = 10,
    whose: ActorId = GOBLIN,
    alone: Boolean = false,
    statBlock: ContentId = GOBLIN_WARRIOR,
): DndState {
    val others = if (alone) emptyArray() else arrayOf(aGoblin(GOBLIN_2) to Square(9, 1))
    val goblin = aGoblin(effects = effects, hp = hp, statBlock = statBlock)
    return anArena(aWizard(3) to Square(5, 9), goblin to Square(5, 1), *others).atTurnOf(whose)
}

class AcidArrowTurnEndTest {
    @Test
    fun `as the goblin's turn ends the acid deals its 2d4 and is gone, then the turn passes`() {
        // Given
        val fight = theBurningGoblin()
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Acid), ACID_ENDED, THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 1, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid from a level 3 slot deals 3d4`() {
        // Given
        val fight = theBurningGoblin(listOf(acidFrom(dice = "3d4")))
        val expected = listOf(damagedBy(GOBLIN, 4, DamageType.Acid), ACID_ENDED, THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 1, 1, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid that drops the goblin with another still standing lets the turn pass`() {
        // Given
        val fight = theBurningGoblin(hp = 1)
        val expected = listOf(damagedBy(GOBLIN, 5, DamageType.Acid), defeated(GOBLIN), ACID_ENDED, THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 2, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid that drops the last goblin ends the fight before any turn passes`() {
        // Given
        val fight = theBurningGoblin(hp = 1, alone = true)
        val expected: Combat? = null

        // When
        val actual = fight.played(DndFrame.EndTurn, 2, 3).state.combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as another goblin's turn ends the acid waits, lasting to the end of the wizard's turn now begun`() {
        // Given
        val fight = theBurningGoblin(whose = GOBLIN_2)
        val expected = listOf(THE_TURN_PASSES, Occurrence.Own(DndEvent.EffectNarrowed(GOBLIN, acidFrom())))

        // When
        val actual = fight.played(DndFrame.EndTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleeping goblin's acid wakes it before it would save again`() {
        // Given
        val fight = theBurningGoblin(listOf(putToSleep(), acidFrom()))
        val expected = listOf(
            damagedBy(GOBLIN, 5, DamageType.Acid), Occurrence.Own(DndEvent.EffectRanOut(GOBLIN, putToSleep())), ACID_ENDED, THE_TURN_PASSES,
        )

        // When
        val actual = fight.played(DndFrame.EndTurn, 2, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an acid-immune goblin asleep loses the acid unhurt, then saves again`() {
        // Given
        val fight = theBurningGoblin(listOf(putToSleep(), acidFrom()), statBlock = testMonster("acid-immune"))
        val expected = listOf(
            ACID_ENDED, aGoblinSavingAgainstSleep(GOBLIN, 15, 14),
            Occurrence.Own(DndEvent.EffectEnded(GOBLIN, SLEEPING, ActorId.PLAYER)), THE_TURN_PASSES,
        )

        // When
        val actual = fight.played(DndFrame.EndTurn, 2, 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rest of the turn's end, run with the acid still on the goblin, passes the turn and leaves the acid be`() {
        // Given
        val fight = theBurningGoblin()
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dead by the end of its turn takes no acid`() {
        // Given
        val fight = theBurningGoblin(hp = 0)
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn).events

        // Then
        assertEquals(expected, actual)
    }
}
