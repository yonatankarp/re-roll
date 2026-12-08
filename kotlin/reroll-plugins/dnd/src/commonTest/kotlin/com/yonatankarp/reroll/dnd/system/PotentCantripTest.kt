package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What an Evoker's missed cantrip still deals: its damage rolled as a hit's would be, at the cantrip's tier, then halved
// and rounded down; then whether the fight is over is asked.

private val PLAYER = ActorId.PLAYER

/** What the half of the player's miss with [action] deals the goblin in this fight, on dice showing [faces]. */
private fun DndState.missOf(action: KnownAction.Id, vararg faces: Int) =
    ARENA_RULES.runFrame(DndFrame.ApplyMiss(PLAYER, action, GOBLIN), this, ScriptedDice(faces.toList())).let { it.events to it.next }

private fun dealing(amount: Int, type: DamageType = DamageType.Fire) =
    listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, amount, critical = false, massive = false, type = type))) to
        listOf(Next.Run(DndFrame.CheckCombatEnd))

class PotentCantripTest {
    @Test
    fun `an evoker's fire bolt that misses is followed by half its damage`() {
        // Given
        val expected = listOf(Next.Run(DndFrame.ApplyMiss(PLAYER, CAST_FIRE_BOLT, GOBLIN)))

        // When
        val actual = ARENA_RULES.runFrame(
            DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN), facingAGoblin(anEvoker()), ScriptedDice(listOf(2)),
        ).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fire bolt rolling 7 deals 3`() {
        // Given
        val expected = dealing(3)

        // When
        val actual = facingAGoblin(anEvoker()).missOf(CAST_FIRE_BOLT, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fire bolt rolling 8 deals 4`() {
        // Given
        val expected = dealing(4)

        // When
        val actual = facingAGoblin(anEvoker()).missOf(CAST_FIRE_BOLT, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fire bolt rolling 1 deals nothing, and the fight's end is still asked`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(Next.Run(DndFrame.CheckCombatEnd))

        // When
        val actual = facingAGoblin(anEvoker()).missOf(CAST_FIRE_BOLT, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ray of frost rolling 7 deals 3`() {
        // Given
        val expected = dealing(3, DamageType.Cold)

        // When
        val actual = facingAGoblin(anEvoker()).missOf(CAST_RAY_OF_FROST, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 evoker halves the sum of fire bolt's two dice`() {
        // Given
        val expected = dealing(6)

        // When
        val actual = facingAGoblin(anEvoker(level = 5)).missOf(CAST_FIRE_BOLT, 7, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the half that drops the goblin defeats it and ends the fight`() {
        // Given
        val expected: Combat? = null

        // When
        val actual = facingAGoblin(anEvoker(), hp = 3).played(DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN), 2, 7).state.combat

        // Then
        assertEquals(expected, actual)
    }
}
