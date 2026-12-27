package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// After an action the turn goes on while it offers something besides ending it, and running from the fight is not
// such a thing. The fighter on 5,5, its action and Bonus Action spent, held in place by the goblin warrior beside it on
// 6,5, so its turn offers nothing else unless the test gives it something.

private val PLAYER = ActorId.PLAYER
private val THE_DAGGER = srdItem("dagger")
private val GOES_ON = emptyList<Occurrence<DndEvent>>()
private val ENDS = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

private fun theFighter(vararg conditions: Condition) =
    thePlayer(SRD_FIGHTER, effects = (listOf(Condition.Grappled) + conditions).map { given(it, by = GOBLIN) })
        .copy(budget = ACTION_AND_BONUS_ACTION_SPENT)

private fun aFight(fighter: Actor = theFighter(), options: Encounter.Options = NO_WAY_OUT) =
    anArena(fighter to Square(5, 5), aGoblin() to Square(6, 5), options = options)

/** The fight with the fighter's daggers lying on [at], in turn. */
private fun daggersOn(vararg at: Square) = aFight().after(at.map { Occurrence.Own(DndEvent.WeaponThrown(PLAYER, THE_DAGGER, it)) })

private fun DndState.afterActionOf(actor: ActorId) = ARENA_RULES.runFrame(DndFrame.AfterAction(actor), this, noDice()).events

class TurnGoesOnTest {
    @Test
    fun `with nothing left to do the fighter's turn ends`() {
        // Given
        val expected = ENDS

        // When
        val actual = aFight().afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger lying beside the fighter keeps its turn going, to pick it up`() {
        // Given
        val expected = GOES_ON

        // When
        val actual = daggersOn(Square(5, 6)).afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger lying 10 feet off does not keep the fighter's turn going`() {
        // Given
        val expected = ENDS

        // When
        val actual = daggersOn(Square(5, 7)).afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger beside a fighter that has picked one up this turn does not keep its turn going`() {
        // Given
        val picked = daggersOn(Square(5, 6), Square(4, 6)).after(listOf(Occurrence.Own(DndEvent.ItemPickedUp(PLAYER, 0))))
        val expected = ENDS

        // When
        val actual = picked.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight the party may run from does not keep the fighter's turn going`() {
        // Given
        val fleeable = aFight(options = Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = false))
        val expected = ENDS

        // When
        val actual = fleeable.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter with no square keeps its turn going, to stand up`() {
        // Given
        val fight = aFight(theFighter(Condition.Prone)).withoutSquare(PLAYER)
        val expected = GOES_ON

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric at full health with its Bonus Action left keeps its turn going, to cast Healing Word`() {
        // Given
        val cleric = thePlayer(SRD_CLERIC, effects = listOf(given(Condition.Grappled, by = GOBLIN))).copy(budget = ACTION_SPENT)
        val expected = GOES_ON

        // When
        val actual = anArena(cleric to Square(5, 5), aGoblin() to Square(6, 5)).afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranger with its Bonus Action left but no foe in range of Hunter's Mark ends its turn`() {
        // Given: the ranger has moved its whole speed, and the goblin is far off
        val ranger = aFavoredRanger().copy(budget = ACTION_SPENT)
        val fight = anArena(ranger to Square(1, 1), aGoblin() to Square(28, 28)).standing(PLAYER, Square(1, 1), moved = 30)
        val expected = ENDS

        // When
        val actual = FAVORED_RANGER_RULES.runFrame(DndFrame.AfterAction(PLAYER), fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halted fighter's turn ends though it has its action and somewhere to move`() {
        // Given
        val halted = thePlayer(SRD_FIGHTER).copy(effects = listOf(halted()))
        val expected = listOf(Occurrence.Own(DndEvent.HaltEnded(PLAYER, PLAYER))) + ENDS

        // When
        val actual = anArena(halted to Square(5, 5), aGoblin() to Square(9, 9)).afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
