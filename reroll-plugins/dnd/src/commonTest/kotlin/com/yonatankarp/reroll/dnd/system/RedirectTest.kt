package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction that hands an attack on to an ally, as the SRD goblin boss's Redirect Attack (the dodging
// boss, SaveReactionFixture): the fighter (longsword) on 5,5 swings at the boss on 5,4, a Small guard on 6,4 beside it
// or on 8,4, 15 feet off, and a Large brute on 4,4 where one stands; or a Small guard of its own side on 4,4 clawing at
// it, first in the Initiative order.

private val BOSS = ActorId("boss")
private val GUARD = ActorId("guard")
private val BRUTE = ActorId("brute")
private val TRAITOR = ActorId("traitor")
private val CLAW = KnownAction.Id.Printed(0)
private val PLAYER = ActorId.PLAYER

private val NO_REACTION = Actor.Budget(action = true, bonusAction = true, reaction = false)

private fun aBoss(budget: Actor.Budget = Actor.Budget.Whole) = fighter(BOSS, Actor.Side.Enemy, hp = 30, budget = budget, statBlock = A_DODGING_BOSS)

private fun aGuard(side: Actor.Side = Actor.Side.Enemy, budget: Actor.Budget = Actor.Budget.Whole) =
    fighter(GUARD, side, hp = 30, budget = budget, statBlock = A_SMALL_GUARD)

private fun aFight(
    boss: Actor = aBoss(),
    fighter: Actor = thePlayer(SRD_FIGHTER),
    guard: Actor = aGuard(),
    guardAt: Square = Square(6, 4),
): DndState = anArena(fighter to Square(5, 5), boss to Square(5, 4), guard to guardAt)

// An 11 on each d20 drawn.
private fun DndState.swingAtTheBoss(opportunity: Boolean = false): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, BOSS, opportunity = opportunity), this, ScriptedDice(listOf(11, 11)))

private fun swappedWith(ally: ActorId, at: Square) = Pair(
    listOf(
        DndEvent.BudgetSpent(BOSS, Actor.Budget.Part.Reaction, place = REACTION_PLACE),
        DndEvent.Moved(BOSS, at, 0),
        DndEvent.Moved(ally, Square(5, 4), 0),
    ).map { Occurrence.Own(it) },
    listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.AttackRoll(PLAYER, LONGSWORD, ally))),
)

private fun SystemResult<DndEvent, DndFrame, DndResume>.told() = events to next

class RedirectTest {
    @Test
    fun `the boss swaps with the guard beside it before the roll and the attack goes on at the guard`() {
        // Given
        val expected = swappedWith(GUARD, Square(6, 4))

        // When
        val actual = aFight().swingAtTheBoss().told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attack handed on is rolled at a guard with no reaction of its own where the boss stood`() {
        // Given
        val fight = aFight(guard = aGuard(budget = NO_REACTION))
        val expected = Square(5, 4) to reported(PLAYER, LONGSWORD, 11, 16, GUARD, 12, A_HIT)

        // When
        val swapped = fight.after(fight.swingAtTheBoss().events)
        val rolled = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GUARD), swapped, ScriptedDice(listOf(11))).events.first()
        val actual = swapped.combat?.placement?.positions?.get(GUARD) to rolled

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 15 feet off takes nothing over`() {
        // Given
        val expected = reported(PLAYER, LONGSWORD, 11, 16, BOSS, 12, A_HIT)

        // When
        val actual = aFight(guardAt = Square(8, 4)).swingAtTheBoss().events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a large ally beside it takes nothing over, and the small one past it does`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aBoss() to Square(5, 4),
            fighter(BRUTE, Actor.Side.Enemy, hp = 30, statBlock = A_LARGE_BRUTE) to Square(4, 4), aGuard() to Square(6, 4),
        )
        val expected = swappedWith(GUARD, Square(6, 4))

        // When
        val actual = fight.swingAtTheBoss().told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature of the other side beside it is no ally to hand the attack to`() {
        // Given
        val expected = reported(PLAYER, LONGSWORD, 11, 16, BOSS, 12, A_HIT)

        // When
        val actual = aFight(guard = aGuard(Actor.Side.Party)).swingAtTheBoss().events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a boss with its reaction spent takes the attack`() {
        // Given
        val expected = reported(PLAYER, LONGSWORD, 11, 16, BOSS, 12, A_HIT)

        // When
        val actual = aFight(aBoss(NO_REACTION)).swingAtTheBoss().events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a boss kept from taking reactions takes the attack`() {
        // Given
        val expected = reported(PLAYER, LONGSWORD, 11, 16, BOSS, 12, A_HIT)

        // When
        val actual = aFight(aBoss().takingNoReactions()).swingAtTheBoss().events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a boss that cannot see an invisible attacker swaps with no one`() {
        // Given
        val expected = emptyList<DndEvent.Moved>()

        // When
        val invisible = thePlayer(SRD_FIGHTER, effects = listOf(conditioned(Condition.Invisible)))
        val actual = aFight(fighter = invisible).swingAtTheBoss().moves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack is not handed on`() {
        // Given
        val expected = emptyList<DndEvent.Moved>()

        // When
        val actual = aFight().swingAtTheBoss(opportunity = true).moves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a medium ally beside it takes the attack over`() {
        // Given
        val fight = aFight(guard = fighter(GUARD, Actor.Side.Enemy, hp = 30, statBlock = A_MEDIUM_GUARD))
        val expected = swappedWith(GUARD, Square(6, 4))

        // When
        val actual = fight.swingAtTheBoss().told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 10 feet off takes nothing over`() {
        // Given
        val fight = aFight(guardAt = Square(7, 4))
        val expected = emptyList<DndEvent.Moved>()

        // When
        val actual = fight.swingAtTheBoss().moves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a down ally beside it takes nothing over`() {
        // Given
        val fight = aFight(guard = fighter(GUARD, Actor.Side.Enemy, hp = 0, statBlock = A_SMALL_GUARD))
        val expected = emptyList<DndEvent.Moved>()

        // When
        val actual = fight.swingAtTheBoss().moves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a down boss swaps with no one`() {
        // Given
        val fight = aFight(boss = fighter(BOSS, Actor.Side.Enemy, hp = 0, statBlock = A_DODGING_BOSS))
        val expected = emptyList<DndEvent.Moved>()

        // When
        val actual = fight.swingAtTheBoss().moves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated boss swaps with no one`() {
        // Given
        val stunned = fighter(BOSS, Actor.Side.Enemy, hp = 30, effects = listOf(conditioned(Condition.Stunned)), statBlock = A_DODGING_BOSS)
        val fight = aFight(boss = stunned)
        val expected = emptyList<DndEvent.Moved>()

        // When
        val actual = fight.swingAtTheBoss().moves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker of the boss's own side beside it is never the ally the attack is handed to`() {
        // Given
        val traitor = fighter(TRAITOR, Actor.Side.Enemy, hp = 30, statBlock = A_SMALL_GUARD)
        val fight = anArena(traitor to Square(4, 4), aBoss() to Square(5, 4), aGuard() to Square(6, 4))
        val expected = listOf(DndEvent.Moved(BOSS, Square(6, 4), 0), DndEvent.Moved(GUARD, Square(5, 4), 0))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.AttackRoll(TRAITOR, CLAW, BOSS), fight, ScriptedDice(listOf(11, 11))).moves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky attacker's attack is handed on before it is asked about a luck point`() {
        // Given
        val fight = aFight(fighter = aLuckyWizard(tests = setOf(Passive.Lucky.Test.Attack)))
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GUARD)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, BOSS), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack a luck point was already asked about is not handed on`() {
        // Given
        val fight = aFight(fighter = aLuckyWizard(tests = setOf(Passive.Lucky.Test.Attack)))
        val expected = emptyList<DndEvent.Moved>()

        // When
        val actual = ARENA_RULES.runFrame(
            DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, BOSS).lucked(Luck.Declined), fight, ScriptedDice(listOf(11, 11)),
        ).moves()

        // Then
        assertEquals(expected, actual)
    }
}

private fun SystemResult<DndEvent, DndFrame, DndResume>.moves() =
    events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Moved }
