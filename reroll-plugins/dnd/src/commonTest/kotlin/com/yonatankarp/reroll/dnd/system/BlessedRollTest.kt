package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A blessed creature adds a d4 to its attack rolls and saving throws, Death Saving Throws among them, rolled after the
// d20; Bless counts once however many cast it. The fighter (longsword +5) on 5,5 at a goblin warrior (Armor Class 15)
// with 40 Hit Points on 5,4; the ally, a fighter (Constitution saves +4), dying or not.

private val PLAYER = ActorId.PLAYER
private val CLERIC_2 = ActorId("cleric-2")

private fun theBlessedFighter(vararg effects: ActiveEffect, goblin: List<ActiveEffect> = emptyList()) =
    anArena(thePlayer(SRD_FIGHTER, effects = effects.toList()) to Square(5, 5), aGoblin(hp = 40, effects = goblin) to Square(5, 4))

class BlessedRollTest {
    @Test
    fun `a blessed attack roll adds the d4 rolled after the d20`() {
        // Given
        val fight = theBlessedFighter(*blessedBy(ALLY).toTypedArray())
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 18, GOBLIN, 15, A_HIT)), listOf(10, 3))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage the d4 is rolled after both d20s`() {
        // Given
        val fight = theBlessedFighter(*blessedBy(ALLY).toTypedArray(), goblin = listOf(given(Condition.Prone, by = PLAYER)))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 9, 16, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 9, 2))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 4, 9, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blessed by two casters the fighter still adds one d4`() {
        // Given
        val fight = theBlessedFighter(*(blessedBy(ALLY) + blessedBy(CLERIC_2)).toTypedArray())
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 18, GOBLIN, 15, A_HIT)), listOf(10, 3))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bonuses to attack rolls from two sources each add their dice`() {
        // Given
        val fromAnotherSource = blessedBy(CLERIC_2).map { it.copy(source = ActiveEffect.Source.of("test:other-bless")) }
        val fight = theBlessedFighter(*(blessedBy(ALLY) + fromAnotherSource).toTypedArray())
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 22, GOBLIN, 15, A_HIT)), listOf(10, 3, 4))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed save the d20 alone would fail is saved with the d4`() {
        // Given
        val ally = anAlly().copy(effects = blessedBy(PLAYER))
        val expected = Saved(true, aSave(ALLY, Ability.Constitution, 12, 7, 12), listOf(7, 1))

        // When
        val actual = saving(ally, Ability.Constitution, 12, 7, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed death saving throw of 9 succeeds with the d4`() {
        // Given
        val dying = anAlly(hp = 0).copy(effects = blessedBy(PLAYER))
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(ALLY, face(9), 10)))

        // When
        val actual = dying.deathSaving(DndState(listOf(dying)), ScriptedDice(listOf(9, 1)), SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed death saving throw of 5 still fails`() {
        // Given
        val dying = anAlly(hp = 0).copy(effects = blessedBy(PLAYER))
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(ALLY, face(5), 9)))

        // When
        val actual = dying.deathSaving(DndState(listOf(dying)), ScriptedDice(listOf(5, 4)), SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to saving throws alone adds nothing to an attack roll`() {
        // Given
        val fight = theBlessedFighter(blessedBy(ALLY).last())
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to attack rolls alone adds nothing to a save`() {
        // Given
        val ally = anAlly().copy(effects = listOf(blessedBy(PLAYER).first()))
        val expected = Saved(false, aSave(ALLY, Ability.Constitution, 12, 7, 11), listOf(7))

        // When
        val actual = saving(ally, Ability.Constitution, 12, 7, 1)

        // Then
        assertEquals(expected, actual)
    }
}
