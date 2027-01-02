package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Parry adds 2 to a goblin warrior's Armor Class of 15 against an attack roll that hits it, with its
// Reaction, taken at once and only where it turns the hit into a miss. The fighter (longsword +5, shortbow +3) on 5,5,
// the goblin beside it on 5,4, or 25 feet off on 5,0 for the shortbow, on the faces given.

private val PLAYER = ActorId.PLAYER

private fun dice(vararg faces: Int) = ScriptedDice(faces.toList())

/** A goblin warrior with a Parry against melee attacks, or [statBlock], on [budget]. */
private fun aParryingGoblin(statBlock: ContentId = PARRYING_GOBLIN, budget: Actor.Budget = Actor.Budget.Whole): Actor =
    fighter(GOBLIN, Actor.Side.Enemy, hp = 10, budget = budget, statBlock = statBlock)

/** The fighter, as [fighter] says, with [goblin] beside it, or at [goblinAt]. */
private fun aFight(goblin: Actor = aParryingGoblin(), fighter: Actor = thePlayer(SRD_FIGHTER), goblinAt: Square = Square(5, 4)): DndState =
    anArena(fighter to Square(5, 5), goblin to goblinAt)

private fun DndState.swing(vararg faces: Int): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), this, dice(*faces))

private fun DndState.shoot(vararg faces: Int): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, SHORTBOW, GOBLIN), this, dice(*faces))

private val PARRIED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Reaction, place = PARRY_PLACE))

// Where the goblin warriors print their Parry, after their Scimitar and Shortbow.
private const val PARRY_PLACE = 2

private val NO_REACTION = Actor.Budget(action = true, bonusAction = true, reaction = false)

class ParryTest {
    @Test
    fun `a longsword hit short of the parried armor class is a miss at it, the goblins reaction spent, and goes on as a miss`() {
        // Given
        val expected = listOf(reported(PLAYER, LONGSWORD, 11, 16, GOBLIN, 17, A_MISS), PARRIED) to
            listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.MasteryMiss(PLAYER, LONGSWORD, GOBLIN)))

        // When
        val result = aFight().swing(11)
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longsword hit that reaches the parried armor class still hits and the goblin keeps its reaction`() {
        // Given
        val expected = listOf(reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT))

        // When
        val actual = aFight().swing(12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longsword miss is not parried and the goblin keeps its reaction`() {
        // Given
        val expected = listOf(reported(PLAYER, LONGSWORD, 5, 10, GOBLIN, 15, A_MISS))

        // When
        val actual = aFight().swing(5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit is never parried, though its total falls short of the parried armor class`() {
        // Given: five levels of Exhaustion take 10 from the roll
        val expected = listOf(reported(PLAYER, LONGSWORD, 20, 15, GOBLIN, 15, A_CRITICAL_HIT))

        // When
        val actual = aFight(fighter = thePlayer(SRD_FIGHTER, exhaustion = 5)).swing(20).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its reaction spent does not parry`() {
        // Given
        val expected = listOf(reported(PLAYER, LONGSWORD, 11, 16, GOBLIN, 15, A_HIT))

        // When
        val actual = aFight(aParryingGoblin(budget = NO_REACTION)).swing(11).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept from taking reactions does not parry`() {
        // Given
        val expected = listOf(reported(PLAYER, LONGSWORD, 11, 16, GOBLIN, 15, A_HIT))

        // When
        val actual = aFight(aParryingGoblin().takingNoReactions()).swing(11).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated goblin does not parry`() {
        // Given
        val stunned = aParryingGoblin().copy(effects = listOf(conditioned(Condition.Incapacitated)))
        val expected = listOf(reported(PLAYER, LONGSWORD, 11, 16, GOBLIN, 15, A_HIT))

        // When
        val actual = aFight(stunned).swing(11).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a parry against melee attacks does not answer a shortbow hit`() {
        // Given
        val expected = listOf(reported(PLAYER, SHORTBOW, 12, 15, GOBLIN, 15, A_HIT))

        // When
        val actual = aFight(goblinAt = Square(5, 0)).shoot(12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a parry against any attack answers a shortbow hit`() {
        // Given
        val expected = listOf(reported(PLAYER, SHORTBOW, 12, 15, GOBLIN, 17, A_MISS), PARRIED)

        // When
        val actual = aFight(aParryingGoblin(PARRYING_ANY_HIT_GOBLIN), goblinAt = Square(5, 0)).shoot(12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an inspired player whose hit is parried is not asked to reroll`() {
        // Given
        val inspired = thePlayer(SRD_FIGHTER).copy(heroicInspiration = true)
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.MasteryMiss(PLAYER, LONGSWORD, GOBLIN)))

        // When
        val actual = aFight(fighter = inspired).swing(10).next

        // Then
        assertEquals(expected, actual)
    }
}
