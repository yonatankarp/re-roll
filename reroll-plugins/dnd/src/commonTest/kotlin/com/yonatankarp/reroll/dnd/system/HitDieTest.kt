package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

// A_FRAIL_FIGHTER's Constitution modifier.
private const val FRAIL = -3

/** A Hit Die spent: a [sides]-sided die showing [face], with [bonus] from Constitution, that heals [amount]. */
private fun healedByHitDie(face: Int, amount: Int, sides: Int = 10, bonus: Int = 2) = listOf(
    Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.HitDice, 1)),
    Occurrence.Own(DndEvent.DieRolled(PLAYER, DndEvent.DieRolled.What.HitDie, sides, face, bonus, face + bonus)),
    Occurrence.Own(DndEvent.Healed(PLAYER, amount)),
)

private fun DndState.spendingOn(vararg faces: Int) = running(DndFrame.SpendHitDie(restStart()), ScriptedDice(faces.toList()))

class HitDieTest {
    @Test
    fun `a hit die heals its roll and the Constitution modifier`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 5)
        val expected = healedByHitDie(3, 5)

        // When
        val actual = run.spendingOn(3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the maximum is lost`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 5)
        val expected = healedByHitDie(10, 7)

        // When
        val actual = run.spendingOn(10).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die that heals exactly the hit points missing heals all of them`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 5)
        val expected = healedByHitDie(5, 7)

        // When
        val actual = run.spendingOn(5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's d6 heals with its Constitution too`() {
        // Given
        val run = aRunAs(SRD_WIZARD).withPlayerAt(hp = 2)
        val expected = healedByHitDie(1, 3, sides = 6)

        // When
        val actual = run.spendingOn(1).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die heals at least 1 whatever the Constitution`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(2, build = A_FRAIL_FIGHTER)
        val expected = healedByHitDie(1, 1, bonus = FRAIL)

        // When
        val actual = run.spendingOn(1).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poor Constitution takes from what a hit die heals`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(2, build = A_FRAIL_FIGHTER)
        val expected = healedByHitDie(6, 3, bonus = FRAIL)

        // When
        val actual = run.spendingOn(6).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the next hit die is the next level's`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, hitDiceSpent(1), A_FIGHTER_TURNED_ROGUE)
        val expected = healedByHitDie(8, 10, sides = 8)

        // When
        val actual = run.spendingOn(8).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying character, which a rest needs 1 hit point to start, spends no hit die and stays dying`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 0, deathSaves = Actor.DeathSaves(1, 1)) }
        val expected = Pair(0, Actor.DeathSaves(1, 1))

        // When
        val player = run.after(run.spendingOn(4).events).player
        val actual = Pair(player.hp, player.deathSaves)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die rolls on seeded dice`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 5)
        val expected = healedByHitDie(3, 5)

        // When
        val actual = run.running(DndFrame.SpendHitDie(run.restStart()), seeded("rest-1")).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after spending a hit die the rest goes on`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 5)
        val expected = listOf(DndFrame.ShortRestStep(run.restStart()))

        // When
        val actual = run.spendingOn(3).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the next level's hit die is the one rolled`() {
        // Given: seeds, and what the second level's d8 heals on each
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, hitDiceSpent(1), A_FIGHTER_TURNED_ROGUE)
        val table = listOf("rest-2" to 4, "rest-3" to 7, "rest-4" to 4)
        val expected = table.map { (_, face) -> healedByHitDie(face, face + 2, sides = 8) }

        // When
        val actual = table.map { (seed, _) -> run.running(DndFrame.SpendHitDie(run.restStart()), seeded(seed)).events }

        // Then
        assertEquals(expected, actual)
    }
}
