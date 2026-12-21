package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_SICKNESS
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion weighing Ray of Sickness at a goblin: the 2d8 it likely deals, as a share of the goblin's Hit
// Points, and the chance it hits times Poisoned's quarter of the goblin's round for the one round it lasts of the
// fight's likely rounds, nothing on a goblin already Poisoned; less the slot's price. The wizard knowing it on 5,5, a
// goblin warrior 20 feet north on 5,1 (a second on 9,1 in the longer fight), the cleric player far off on 20,20.

private val G1 = goblinNumbered(1)

private val THE_RAY_AT_G1 = TurnChoice.Use(KnownAction.Id.Cast(RAY_OF_SICKNESS.id), G1, TurnChoice.Use.Looks.HitPoints(0))

private fun theWizardBefore(vararg goblins: Actor): DndState = anArena(
    aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, WIZARD_LEVELLED + RAY_OF_SICKNESS).built()) to Square(5, 5),
    *goblins.mapIndexed { index, goblin -> goblin to Square(5 + 4 * index, 1) }.toTypedArray(),
    thePlayer(SRD_CLERIC) to Square(20, 20),
)

class RayOfSicknessWorthTest {
    @Test
    fun `the ray at an unhurt goblin is worth its damage and the poison it likely leaves`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1))
        val expected = 1.2538246875000005

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(THE_RAY_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the ray at a goblin nearly dead is worth what little is left of it and the poison`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1, hp = 3))
        val expected = 0.8337656250000007

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(THE_RAY_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the ray at a goblin already poisoned is worth its damage alone`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1, effects = listOf(given(Condition.Poisoned, by = ActorId.PLAYER))))
        val expected = 0.4642558593750002

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(THE_RAY_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the poison counts for the one round it lasts of a fight likely to last longer`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1), aGoblin(goblinNumbered(2)))
        val expected = 1.4361561859772252

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(THE_RAY_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the poison on a goblin with no attack counts a quarter of an average foe's round`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1, statBlock = HARMLESS), aGoblin(goblinNumbered(2)))
        val expected = -0.14817706043928758

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(THE_RAY_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }
}
