package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.infernalSorcerer
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Innate Sorcery raises only the sorcerer's Sorcerer spells: a spell its species gives is not one, though the sorcerer
// casts it. An unleashed tiefling sorcerer of the infernal legacy, whose Fire Bolt is its legacy's and whose Ray of Frost
// it learned at its sorcerer level, 20 feet from a goblin of Armor Class 15.

private val INFERNAL_SORCERER = pregen("infernal-sorcerer", "Tiefling Sorcerer", infernalSorcerer().built(), "dagger")

private fun theUnleashedTiefling() = aSorcerer(*unleashed(13).toTypedArray(), pregen = INFERNAL_SORCERER)

/** The d20s [spell]'s attack at the goblin takes on d20s showing [faces]. */
private fun DndState.d20sOf(spell: KnownAction.Id, vararg faces: Int): List<Int> {
    val dice = ScriptedDice(faces.toList())
    running(DndFrame.AttackRoll(ActorId.PLAYER, spell, GOBLIN), dice)
    return faces.take(faces.size - dice.left.size)
}

class InnateSorceryOriginSpellsTest {
    @Test
    fun `its legacy's fire bolt rolls one d20`() {
        // Given
        val expected = listOf(5)

        // When
        val actual = aGoblinOffFromTheSorcerer(theUnleashedTiefling()).d20sOf(KnownAction.Id.Cast(FIRE_BOLT.id), 5, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its ray of frost learned as a sorcerer keeps the higher of two d20s`() {
        // Given
        val expected = listOf(5, 17)

        // When
        val actual = aGoblinOffFromTheSorcerer(theUnleashedTiefling()).d20sOf(KnownAction.Id.Cast(RAY_OF_FROST.id), 5, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its save dc for its legacy's spell is its own, 10`() {
        // Given
        val expected = 10

        // When
        val actual = theUnleashedTiefling().spellSaveDc(FIRE_BOLT.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its save dc for a spell learned as a sorcerer is raised to 11`() {
        // Given
        val expected = 11

        // When
        val actual = theUnleashedTiefling().spellSaveDc(MAGIC_MISSILE.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
