package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.draconicSorcerer
import com.yonatankarp.reroll.dnd.character.sorcererTaking
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.A_COMMANDING_FEAT
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Innate Sorcery raises a Draconic Sorcerer's Draconic Spells, which it always has prepared, as it does the spells it
// learned as a sorcerer: Chromatic Orb's attack rolls two d20s and keeps the higher, and Command's save DC is 11, not
// 10. A spell a feat keeps prepared is no sorcerer spell, so its DC stays 10. The level 3 sorcerer made from the wizard
// pregen (Charisma 10, spell save DC 10), 20 feet from a goblin of Armor Class 15.

private val DRACONIC_SORCERER = pregen("draconic-sorcerer", "Human Sorcerer", draconicSorcerer().built(), "dagger")

private val COMMANDING_SORCERER = pregen("commanding-sorcerer", "Human Sorcerer", sorcererTaking(A_COMMANDING_FEAT).built(), "dagger")

private val THE_ORB_CAST = KnownAction.Id.Cast(CHROMATIC_ORB.id)

private fun calmDragon(): Actor = aSorcerer(pregen = DRACONIC_SORCERER)

private fun unleashedDragon(): Actor = aSorcerer(*unleashed(13).toTypedArray(), pregen = DRACONIC_SORCERER)

/** The d20s [spell]'s attack at the goblin takes on d20s showing [faces]. */
private fun DndState.d20sOf(spell: KnownAction.Id, vararg faces: Int): List<Int> {
    val dice = ScriptedDice(faces.toList())
    running(DndFrame.AttackRoll(ActorId.PLAYER, spell, GOBLIN), dice)
    return faces.take(faces.size - dice.left.size)
}

class InnateSorceryDraconicSpellsTest {
    @Test
    fun `an unleashed draconic sorcerer's chromatic orb keeps the higher of two d20s`() {
        // Given
        val expected = listOf(5, 17)

        // When
        val actual = aGoblinOffFromTheSorcerer(unleashedDragon()).d20sOf(THE_ORB_CAST, 5, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm draconic sorcerer's chromatic orb rolls one d20`() {
        // Given
        val expected = listOf(5)

        // When
        val actual = aGoblinOffFromTheSorcerer(calmDragon()).d20sOf(THE_ORB_CAST, 5, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed draconic sorcerer's save dc for command is 11`() {
        // Given
        val expected = 11

        // When
        val actual = unleashedDragon().spellSaveDc(COMMAND.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm draconic sorcerer's save dc for command is 10`() {
        // Given
        val expected = 10

        // When
        val actual = calmDragon().spellSaveDc(COMMAND.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's save dc for command a feat keeps prepared is 10`() {
        // Given
        val expected = 10

        // When
        val actual = aSorcerer(*unleashed(13).toTypedArray(), pregen = COMMANDING_SORCERER).spellSaveDc(COMMAND.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
