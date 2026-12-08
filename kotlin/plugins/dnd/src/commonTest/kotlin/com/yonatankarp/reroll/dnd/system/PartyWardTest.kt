package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion weighing Mage Armor: a twentieth of an average foe's round while the fight lasts, nothing where its
// own Mage Armor already holds the creature, less the slot's price; never worth the slot against a goblin. The wizard on
// 5,5 at level 1, a goblin warrior 20 feet north on 5,1, the fighter player far off on 20,20.

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private val G1 = goblinNumbered(1)

private fun aWizardCompanion(effects: List<ActiveEffect> = emptyList()): Actor =
    aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1).built(), effects = effects)

private fun theWizardBeforeAGoblin(wizard: Actor = aWizardCompanion(), playerAt: Square = Square(20, 20)): DndState =
    theCompanionAmong(wizard, aGoblin(G1) to Square(5, 1), playerAt = playerAt)

private fun mageArmorOn(target: ActorId, hp: Int) =
    TurnChoice.Cast(MAGE_ARMOR.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(hp)))

class PartyWardTest {
    @Test
    fun `mage armor on itself is worth less than its slot`() {
        // Given
        val fight = theWizardBeforeAGoblin()
        val expected = -0.5829140625000001

        // When
        val actual = fight.worthOfTheTurns(mageArmorOn(ALLY, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor on the fighter beside it in chain mail is weighed the same`() {
        // Given
        val fight = theWizardBeforeAGoblin(playerAt = Square(6, 5))
        val expected = -0.5829140625000001

        // When
        val actual = fight.worthOfTheTurns(mageArmorOn(ActorId.PLAYER, 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor where its own already holds is worth nothing`() {
        // Given
        val fight = theWizardBeforeAGoblin(aWizardCompanion(listOf(mageArmorFrom(ALLY))))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(mageArmorOn(ALLY, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor where another's holds is still weighed, at the goblin's lesser round against armor class 15`() {
        // Given
        val fight = theWizardBeforeAGoblin(aWizardCompanion(listOf(mageArmorFrom(ActorId.PLAYER))))
        val expected = -0.490875

        // When
        val actual = fight.worthOfTheTurns(mageArmorOn(ALLY, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard casts magic missile rather than mage armor`() {
        // Given
        val fight = theWizardBeforeAGoblin()
        val expected = Option.Id("$MAGIC_MISSILE_KEY|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under its own mage armor the goblin's round is less, and so is what a cantrip is worth`() {
        // Given
        val fight = theWizardBeforeAGoblin(aWizardCompanion(listOf(mageArmorFrom(ALLY))))
        val expected = 0.7337137500000002

        // When
        val actual = fight.worthOfTheTurns(TurnChoice.Use(CAST_FIRE_BOLT, G1, UNHURT))

        // Then
        assertEquals(expected, actual)
    }
}
