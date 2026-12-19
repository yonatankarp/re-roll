package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Graze: a miss with a mastered weapon is followed by its mastery, and Graze deals a target still up the modifier of
// the ability the weapon is used with (the fighter's Strength, +3) as damage of the weapon's type; then whether the fight
// is over is asked. No other mastery does anything on a miss. The fighter mastering the weapon on 5,5 and a goblin
// warrior on 5,4.

private val PLAYER = ActorId.PLAYER
private val NOTHING = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()
private val GRAZED = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 3, critical = false, massive = false, type = DamageType.Slashing))) to
    listOf(Next.Run(DndFrame.CheckCombatEnd))

class GrazeTest {
    @Test
    fun `a greatsword miss is followed by its mastery`() {
        // Given
        val expected = listOf(Next.Run(DndFrame.MasteryMiss(PLAYER, swinging("greatsword"), GOBLIN)))

        // When
        val actual = MASTERY_RULES.runFrame(
            DndFrame.AttackRoll(PLAYER, swinging("greatsword"), GOBLIN), aFighterWithA("greatsword"), ScriptedDice(listOf(2)),
        ).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the greatsword grazes the goblin for the fighter's strength modifier`() {
        // Given
        val expected = GRAZED

        // When
        val actual = aFighterWithA("greatsword").masteryOfTheMiss(swinging("greatsword"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the glaive grazes as the greatsword does`() {
        // Given
        val expected = GRAZED

        // When
        val actual = aFighterWithA("glaive").masteryOfTheMiss(swinging("glaive"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a graze can drop the goblin`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 3, critical = false, massive = false, type = DamageType.Slashing)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)),
        ) to listOf(Next.Run(DndFrame.CheckCombatEnd))

        // When
        val actual = aFighterWithA("greatsword", aGoblin(hp = 2)).masteryOfTheMiss(swinging("greatsword"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already down is not grazed`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aFighterWithA("greatsword", aGoblin(hp = 0)).masteryOfTheMiss(swinging("greatsword"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a maul's miss does nothing`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aFighterWithA("maul").masteryOfTheMiss(swinging("maul"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is grazed once the fight is over`() {
        // Given
        val over = DndState(listOf(theFighterMastering("greatsword"), aGoblin()))
        val expected = NOTHING

        // When
        val actual = over.masteryOfTheMiss(swinging("greatsword"))

        // Then
        assertEquals(expected, actual)
    }
}
