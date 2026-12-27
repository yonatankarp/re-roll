package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An attack that is not made is told as lost, with why, and nothing is rolled or spent for it: no Reaction, no hiding
// given away. An attack that is made as an Opportunity Attack spends its attacker's Reaction then, once. The goblin
// warrior on 5,4 with its Scimitar (5 feet), its turn unless the test says otherwise.

private val PLAYER = ActorId.PLAYER

private fun lost(target: ActorId, why: DndEvent.AttackLost.Why): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Own(DndEvent.AttackLost(GOBLIN, SCIMITAR, target, why)))

private val GOBLINS_REACTION: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Reaction))

/** The goblin's attack roll [frame] in [fight] on a d20 of 15: what happened. */
private fun DndState.rolling(frame: DndFrame.AttackRoll): List<Occurrence<DndEvent>> =
    ARENA_RULES.runFrame(frame, this, ScriptedDice(listOf(15))).events

private fun anOpportunityAttackAtThePlayer(from: Square) =
    DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER, opportunity = true, provokedFrom = from)

class AttackLostTest {
    @Test
    fun `an attack at a downed player with no foe in reach is lost, the player down`() {
        // Given: the ally 10 feet off
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(5, 2))
        val expected = lost(PLAYER, DndEvent.AttackLost.Why.Down)

        // When
        val actual = fight.rolling(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at a player pushed 10 feet away with no foe in reach is lost, the player out of reach`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 6))
        val expected = lost(PLAYER, DndEvent.AttackLost.Why.OutOfReach)

        // When
        val actual = fight.rolling(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack at a player moved off the square it provoked it from is lost, the player moved`() {
        // Given: the player provoked it from 5,5 and stands on 5,6, the ally's turn
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 6), anAlly() to Square(9, 9)).onTurnOf(ALLY)
        val expected = lost(PLAYER, DndEvent.AttackLost.Why.Moved)

        // When
        val actual = fight.rolling(anOpportunityAttackAtThePlayer(Square(5, 5)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack at a downed player is lost and keeps the goblin's reaction`() {
        // Given: the player down where it provoked it, the ally's turn
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(9, 9))
            .onTurnOf(ALLY)
        val expected = lost(PLAYER, DndEvent.AttackLost.Why.Down)

        // When
        val actual = fight.rolling(anOpportunityAttackAtThePlayer(Square(5, 5)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack made spends the goblin's reaction before its roll`() {
        // Given: the player still where it provoked it, the ally's turn
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(9, 9)).onTurnOf(ALLY)
        val expected = listOf(GOBLINS_REACTION, reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT))

        // When
        val actual = fight.rolling(anOpportunityAttackAtThePlayer(Square(5, 5)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack at a player whose walk set out from outside the goblin's reach is made, not lost`() {
        // Given: the player set out from 5,7, 15 feet off, and its walk comes into the goblin's reach and leaves it
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 7), anAlly() to Square(9, 9)).onTurnOf(ALLY)
        val expected = listOf(GOBLINS_REACTION, reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT))

        // When
        val actual = fight.rolling(anOpportunityAttackAtThePlayer(Square(5, 7)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack rolled again with the reaction already spent spends nothing more`() {
        // Given
        val spent = aGoblin().copy(budget = Actor.Budget(action = true, bonusAction = true, reaction = false))
        val fight = anArena(spent to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(9, 9)).onTurnOf(ALLY)
        val expected = listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT))

        // When
        val actual = fight.rolling(anOpportunityAttackAtThePlayer(Square(5, 5)).copy(again = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden goblin whose attack is lost stays hidden`() {
        // Given
        val hidden = aGoblin(effects = hiding(GOBLIN))
        val fight = anArena(hidden to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5))
        val expected = lost(PLAYER, DndEvent.AttackLost.Why.Down)

        // When
        val actual = fight.rolling(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER))

        // Then
        assertEquals(expected, actual)
    }
}
