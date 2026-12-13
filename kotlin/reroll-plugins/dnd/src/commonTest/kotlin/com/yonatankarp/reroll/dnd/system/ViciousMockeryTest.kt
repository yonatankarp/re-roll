package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.VICIOUS_MOCKERY
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The cleric mocking a goblin: the d6 rolled first, then the goblin's Wisdom save against DC 13; a failure takes the
// d6 and leaves the goblin's next attack roll with Disadvantage until the end of the cleric's next turn, after the
// damage. The cleric on 5,5, the goblin 20 feet north on 5,1 (or beside it on 5,4), another on 9,1.

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))
private val THE_GOBLIN_MOCKED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectAdded(GOBLIN, mockedBy(PLAYER)))

private fun theClericFacing(goblin: Actor = aGoblin(), at: Square = Square(5, 1)): DndState =
    anArena(aMockingCleric() to Square(5, 5), goblin to at, aGoblin(GOBLIN_2) to Square(9, 1))

private fun DndState.mocking(vararg faces: Int) = played(castingAt(VICIOUS_MOCKERY.id, GOBLIN), *faces)

private fun theGoblinSaving(natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 13, natural, total))

private fun theGoblinTaking(damage: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(GOBLIN, damage, false, false, DamageType.Psychic))

class ViciousMockeryTest {
    @Test
    fun `a goblin failing its save takes the d6 and is left with disadvantage on its next attack`() {
        // Given
        val fight = theClericFacing()
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(4, 3), theGoblinTaking(3), THE_GOBLIN_MOCKED)

        // When
        val actual = fight.mocking(3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saving takes nothing and is left with nothing`() {
        // Given
        val fight = theClericFacing()
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(18, 17))

        // When
        val actual = fight.mocking(4, 18).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the d6 drops is still left with it, once it is defeated`() {
        // Given
        val fight = theClericFacing(aGoblin(hp = 4))
        val expected = listOf(
            THE_ACTION_SPENT, theGoblinSaving(3, 2), theGoblinTaking(6), Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)),
            THE_GOBLIN_MOCKED,
        )

        // When
        val actual = fight.mocking(6, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mocked goblin's next attack keeps the lower of two d20s and spends the mockery`() {
        // Given
        val mocked = theClericFacing(at = Square(5, 4)).mocking(3, 4).state.atTurnOf(GOBLIN)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Action)),
            reported(GOBLIN, SCIMITAR, 5, 9, PLAYER, 16, A_MISS),
            Occurrence.Own(DndEvent.EffectEnded(GOBLIN, mockedBy(PLAYER).source, null)),
        )

        // When
        val actual = mocked.played(DndFrame.TakeAction(GOBLIN, TurnChoice.Use(SCIMITAR, PLAYER, TurnChoice.Use.Looks.HitPoints(0))), 15, 5).events

        // Then
        assertEquals(expected, actual)
    }
}
