package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.ENTANGLE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion on 5,5 weighing Entangle, aimed where the rules aim it: each goblin caught worth the chance its
// Strength save fails times Restrained's share of its round (or a quarter of an average foe's) for the whole fight, if it
// is not held yet, and a twentieth of its round for the rough ground; a friend caught worth nothing; less the slot's
// price. The cleric player far off on 20,20.

private val AIMED = TurnChoice.Cast(ENTANGLE.id, TurnChoice.Cast.Aim.Area)

/** The wizard companion's turn on 5,5, knowing Entangle, among [others]. */
private fun theWizardAmong(vararg others: Pair<Actor, Square>) =
    anArena(aCompanion(pregen = SRD_WIZARD, build = anEntanglingWizardsBuild()) to Square(5, 5), *others, thePlayer(SRD_CLERIC) to Square(20, 20))

/** Goblin `g`[number] on [square], at [hp], under [effects]. */
private fun goblin(number: Int, square: Square, hp: Int = 10, effects: List<ActiveEffect> = emptyList()) =
    aGoblin(goblinNumbered(number), hp = hp, effects = effects) to square

class EntangleWorthTest {
    @Test
    fun `entangle at a lone goblin is worth its likely hold, less the slot`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5)))
        val expected = 0.5278530468750001

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblins caught are worth both holds`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5)), goblin(2, Square(13, 6)))
        val expected = 1.838647646634616

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a long fight the hold is worth the whole of it, as a held goblin makes no saves to end it`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5), hp = 30), goblin(2, Square(13, 6), hp = 30))
        val expected = 2.0544739359375006

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin another's entangle already holds is worth only the rough ground`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5), effects = listOf(entangledBy(ActorId.PLAYER))), goblin(2, Square(13, 6)))
        val expected = 0.7427767188326324

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three goblins spread wider than the cube are worth only the one it catches`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5)), goblin(2, Square(16, 5)), goblin(3, Square(12, 9)))
        val expected = 1.0020155578125003

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin on 3 hit points is worth less than the slot`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5), hp = 3))
        val expected = -0.6491460937500002

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend caught beside the goblin is aimed away from, so the goblin alone is weighed`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5)), aCompanion(ActorId("f2"), pregen = SRD_CLERIC) to Square(13, 5))
        val expected = 0.49586195312500003

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend caught among eight goblins is worth nothing to them`() {
        // Given
        val ring = listOf(Square(11, 4), Square(12, 4), Square(13, 4), Square(11, 5), Square(13, 5), Square(11, 6), Square(12, 6), Square(13, 6))
        val goblins = ring.mapIndexed { index, square -> goblin(index + 1, square) }.toTypedArray()
        val fight = theWizardAmong(aCompanion(ActorId("f2"), pregen = SRD_CLERIC) to Square(12, 5), *goblins)
        val expected = 7.729318592187502

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion casts it at two goblins together`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5)), goblin(2, Square(13, 6)))
        val expected = Option.Id("$ENTANGLE_KEY|aim")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion fires a bolt at a goblin on 3 hit points rather`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5), hp = 3))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one goblin already held the companion fires at the other`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5), effects = listOf(entangledBy(ActorId.PLAYER))), goblin(2, Square(13, 6)))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g2")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
