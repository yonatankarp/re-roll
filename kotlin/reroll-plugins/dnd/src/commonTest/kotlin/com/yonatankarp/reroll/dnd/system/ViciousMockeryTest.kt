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
// d6 and leaves the goblin's next attack roll with Disadvantage until the end of the goblin's own next turn, after the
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
            reported(GOBLIN, SCIMITAR, 5, 9, PLAYER, 16, A_MISS, setAside = 15),
            Occurrence.Own(DndEvent.EffectEnded(GOBLIN, mockedBy(PLAYER).source, null)),
        )

        // When
        val actual = mocked.played(DndFrame.TakeAction(GOBLIN, TurnChoice.Use(SCIMITAR, PLAYER, TurnChoice.Use.Looks.HitPoints(0))), 15, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mockery ends as the goblin's next turn ends`() {
        // Given
        val mocked = theClericFacing().mocking(3, 4).state.atTurnOf(GOBLIN)
        val expected = listOf(
            Occurrence.Own(DndEvent.EffectEnded(GOBLIN, mockedBy(PLAYER).source, PLAYER)), Occurrence.Own(DndEvent.TurnAdvanced),
        )

        // When
        val actual = mocked.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose turn came before the cleric's stays mocked to the end of its turn next round`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 1), aMockingCleric() to Square(5, 5), aGoblin(GOBLIN_2) to Square(9, 1))
            .atTurnOf(PLAYER)
        val expected = Occurrence.Own(DndEvent.EffectAdded(GOBLIN, mockedBy(PLAYER, round = 2)))

        // When
        val actual = fight.mocking(3, 4).events.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's mockery is the companion's`() {
        // Given
        val fight = anArena(
            aCompanion(pregen = SRD_CLERIC, build = A_MOCKING_CLERICS_BUILD) to Square(5, 5), aGoblin() to Square(5, 1),
            aGoblin(GOBLIN_2) to Square(9, 1), thePlayer(SRD_FIGHTER) to Square(20, 20),
        )
        val mocking = DndFrame.TakeAction(ALLY, TurnChoice.Cast(VICIOUS_MOCKERY.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(0))))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(ALLY, Actor.Budget.Part.Action)), theGoblinSaving(4, 3), theGoblinTaking(3),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, mockedBy(ALLY))),
        )

        // When
        val actual = fight.played(mocking, 3, 4).events

        // Then
        assertEquals(expected, actual)
    }
}
