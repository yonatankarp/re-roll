package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion weighing Acid Arrow: what its hit likely deals, and the acid it leaves, three quarters of the 2d4
// (more for a higher slot) as a share of the foe's Hit Points, times the chance it hits; nothing for the acid where its
// own already burns the foe. The wizard on 5,5 at level 3 (20 Hit Points) with its level 1 slots spent unless the test
// says otherwise, a goblin warrior on 5,1, the fighter player far off on 20,20.

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private val G1 = goblinNumbered(1)
private val G2 = goblinNumbered(2)

private fun aWizardCompanion(level: Int = 3, hp: Int = 20, spent: Actor.Spent = slotsSpent(1 to 4)): Actor =
    aCompanion(pregen = SRD_WIZARD, build = wizardPregen(level).built(), hp = hp, spent = spent)

private fun theWizardBefore(vararg goblins: Pair<Actor, Square>, wizard: Actor = aWizardCompanion()): DndState =
    theCompanionAmong(wizard, *goblins)

private fun acidArrowAt(target: ActorId) = TurnChoice.Use(CAST_ACID_ARROW, target, UNHURT)

class PartyAcidTest {
    @Test
    fun `acid arrow at a goblin is worth its hit and its acid`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1) to Square(5, 1), wizard = aWizardCompanion(spent = Actor.Spent.Nothing))
        val expected = 0.7097835937500001

        // When
        val actual = fight.worthOfTheTurns(acidArrowAt(G1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid arrow at a goblin its own acid burns is worth only its hit`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1, effects = listOf(acidFrom(ALLY))) to Square(5, 1))
        val expected = 0.14401406249999993

        // When
        val actual = fight.worthOfTheTurns(acidArrowAt(G1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid arrow at a goblin another's acid burns is worth its acid too`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1, effects = listOf(acidFrom(ActorId.PLAYER))) to Square(5, 1))
        val expected = 0.7097835937500001

        // When
        val actual = fight.worthOfTheTurns(acidArrowAt(G1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 3 slot its acid is 3d4`() {
        // Given
        val fight = theWizardBefore(
            aGoblin(G1) to Square(5, 1), wizard = aWizardCompanion(level = 5, hp = 32, spent = slotsSpent(1 to 4, 2 to 3)),
        )
        val expected = 0.23453718749999952

        // When
        val actual = fight.worthOfTheTurns(acidArrowAt(G1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid arrow at a goblin on 4 beside an unhurt one is worth it nearly dropping`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1) to Square(5, 1), aGoblin(G2, hp = 4) to Square(7, 1))
        val expected = 2.1002050781249997

        // When
        val actual = fight.worthOfTheTurns(acidArrowAt(G2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with two goblins it still sends its darts where they drop one`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1) to Square(5, 1), aGoblin(G2, hp = 4) to Square(7, 1))
        val expected = Option.Id("$MAGIC_MISSILE_KEY|pick")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin on 3 acid arrow is not worth its slot`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1, hp = 3) to Square(5, 1))
        val expected = -0.5486250000000004

        // When
        val actual = fight.worthOfTheTurns(acidArrowAt(G1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin on 3 fire bolt is cast`() {
        // Given
        val fight = theWizardBefore(aGoblin(G1, hp = 3) to Square(5, 1))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
