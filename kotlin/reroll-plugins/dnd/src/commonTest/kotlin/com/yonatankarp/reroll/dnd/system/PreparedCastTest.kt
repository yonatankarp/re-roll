package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.WIZARD_SPELLBOOK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.spellcasting.HIDEOUS_LAUGHTER
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player's wizard casts once it has chosen what to prepare of its spellbook: the spells it chose, and none it
// left in the book, as its character and as the spell an action casts.

/** A wizard keeping its spellbook, its list holding the six spells of its first book. */
private val BOOK_WIZARD = characterClass(
    "srd52:class/wizard", spellcasting = WIZARD.spellcastingAbility, spellbook = WIZARD_SPELLBOOK,
    spellList = listOf(MAGIC_MISSILE, SHIELD, SLEEP, MAGE_ARMOR, THUNDERWAVE, HIDEOUS_LAUGHTER),
)

/** The player as a new wizard, in the wizard pregen's gear, with its six spells in its book, having chosen to prepare Thunderwave for Mage Armor. */
private fun aWizardPreparingThunderwave(): DndState {
    val book = listOf(MAGIC_MISSILE, SHIELD, SLEEP, MAGE_ARMOR, THUNDERWAVE, HIDEOUS_LAUGHTER).map { spells(it) }
    val build = buildOf(levels = listOf(level(BOOK_WIZARD, *book.toTypedArray()))).built()
    val wizard = thePlayer(SRD_WIZARD).copy(build = build, hp = build.maxHp)
    val chosen = listOf(MAGIC_MISSILE, SHIELD, SLEEP, THUNDERWAVE).map { it.id }
    return THE_RULES.applyEvent(aPartyOf(wizard), DndEvent.SpellsPrepared(ActorId.PLAYER, chosen))
}

class PreparedCastTest {
    @Test
    fun `a wizard casts the spells it chose to prepare, not one it left in its book`() {
        // Given
        val state = aWizardPreparingThunderwave()
        val expected = listOf(MAGIC_MISSILE, SHIELD, SLEEP, THUNDERWAVE).map { it.id }

        // When
        val actual = state.actors.getValue(ActorId.PLAYER).spells(SRD_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action casts a spell the wizard chose to prepare, and none it left in its book`() {
        // Given
        val wizard = aWizardPreparingThunderwave().actors.getValue(ActorId.PLAYER)
        val expected = listOf(THUNDERWAVE.id, null)

        // When
        val actual = listOf(THUNDERWAVE, MAGE_ARMOR).map { wizard.spellOf(KnownAction.Id.Cast(it.id))?.id }

        // Then
        assertEquals(expected, actual)
    }
}
