package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Luck Point marked spent on an attack roll where none can be spent: a save is read before its state is known, so a
// step can hold a point chosen with none left, or by a creature without Lucky for that roll. It plays as declined: one
// d20, nothing spent, never thrown. The wizard's Fire Bolt from 5,5 at a goblin warrior on 5,1, or the goblin's scimitar
// from 5,8 at the wizard on 5,9.

private val PLAYER = ActorId.PLAYER

private val ON_ATTACKS = setOf(Passive.Lucky.Test.Attack)

private val FIRING = DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN)

private fun firing(wizard: Actor): DndState = anArena(wizard to Square(5, 5), aGoblin() to Square(5, 1))

/** The Fire Bolt rolled again with Heroic Inspiration, a 15 kept from the first roll and [luck] carried on. */
private fun rerolledKeeping15(luck: Luck) = DndFrame.Reroll(PLAYER, CAST_FIRE_BOLT, GOBLIN, kept = D20Face.of(15), luck = luck)

class LuckyAttackLetPassTest {
    @Test
    fun `a point chosen for the wizard's attack after every point was spent rolls one d20 and spends nothing`() {
        // Given
        val fight = firing(aLuckyWizard(spent = 3, tests = ON_ATTACKS))
        val expected = listOf(3) to false

        // When
        val events = ARENA_RULES.runFrame(FIRING.lucked(Luck.Spent), fight, ScriptedDice(listOf(3, 15))).events
        val actual = naturalsOf(events) to (luckSpentBy(PLAYER) in events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point chosen for the attack of a wizard whose points go only on saves and checks rolls one d20`() {
        // Given
        val fight = firing(aLuckyWizard())
        val expected = listOf(3) to false

        // When
        val events = ARENA_RULES.runFrame(FIRING.lucked(Luck.Spent), fight, ScriptedDice(listOf(3, 15))).events
        val actual = naturalsOf(events) to (luckSpentBy(PLAYER) in events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point imposed on the goblin's attack by a wizard without lucky has it roll one d20`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 8), aWizard(1) to Square(5, 9))
        val expected = listOf(18)

        // When
        val events = ARENA_RULES.runFrame(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER).lucked(Luck.Imposed), fight, ScriptedDice(listOf(18, 3))).events
        val actual = naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll of a wizard that spent its last point keeps the advantage, the kept 15 beating a 3`() {
        // Given
        val fight = firing(aLuckyWizard(spent = 3, tests = ON_ATTACKS).copy(heroicInspiration = true))
        val expected = listOf(15) to false

        // When
        val events = ARENA_RULES.runFrame(rerolledKeeping15(Luck.Spent), fight, ScriptedDice(listOf(3))).events
        val actual = naturalsOf(events) to (luckSpentBy(PLAYER) in events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll of a wizard without lucky marked as spent counts the new 3, without advantage`() {
        // Given
        val fight = firing(aWizard(1).copy(heroicInspiration = true))
        val expected = listOf(3)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(rerolledKeeping15(Luck.Spent), fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }
}
