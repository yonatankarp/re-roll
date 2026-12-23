package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.WIZARD_SPELLBOOK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.spellcasting.CHARM_PERSON
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.choice.corinAtTheRoadside
import com.yonatankarp.reroll.dnd.view.choice.withBuild
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard's sheet lists the spells it prepares from its spellbook, and the rest of its book under Spellbook: Corin
// Vale at the roadside, a new wizard whose book holds the four spells it prepares and one more learned for the story
// only.

/** The wizard keeping its spellbook, with Thunderwave and Charm Person on its list. */
private val BOOK_WIZARD = characterClass(
    "srd52:class/wizard", levels = WIZARD.levels, spellcasting = WIZARD.spellcastingAbility, spellbook = WIZARD_SPELLBOOK,
    spellList = WIZARD.spellList + THUNDERWAVE + CHARM_PERSON,
)

/** The spells Corin writes in his book, in the order learned. */
private val THE_BOOK = listOf(MAGIC_MISSILE, SHIELD, SLEEP, THUNDERWAVE, CHARM_PERSON)

/** Corin at the roadside with [THE_BOOK] in a book his class keeps, or with [keepsABook] false, in none. */
private fun corinWithHisBook(keepsABook: Boolean = true): DndState {
    val wizard = if (keepsABook) BOOK_WIZARD else characterClass(
        "srd52:class/wizard", levels = WIZARD.levels, spellcasting = WIZARD.spellcastingAbility, spellList = BOOK_WIZARD.spellList,
    )
    return corinAtTheRoadside().withBuild(buildOf(levels = listOf(level(wizard, *THE_BOOK.map { spells(it) }.toTypedArray()))).built())
}

/** The rows of the player's sheet's section titled [title], each by its label. */
private fun DndState.rowsOf(title: String): List<String>? =
    THE_VIEW.party(this).first { it.actor == ActorId.PLAYER }.sections.firstOrNull { it.title == title }?.rows?.map { it.label }

class SpellbookRowsTest {
    @Test
    fun `the spellbook lists the spell the wizard keeps in its book past the four it prepares, with its level`() {
        // Given
        val corin = corinWithHisBook()
        val expected = listOf("srd52:spell/charm-person (1)")

        // When
        val actual = corin.rowsOf("Spellbook")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the wizard chose what to prepare its spellbook lists the spell it left out`() {
        // Given
        val chosen = listOf(MAGIC_MISSILE, SHIELD, SLEEP, CHARM_PERSON).map { it.id }
        val corin = THE_RULES.applyEvent(corinWithHisBook(), DndEvent.SpellsPrepared(ActorId.PLAYER, chosen))
        val expected = listOf("srd52:spell/thunderwave (1)")

        // When
        val actual = corin.rowsOf("Spellbook")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose class keeps no spellbook has no spellbook on its sheet`() {
        // Given
        val corin = corinWithHisBook(keepsABook = false)
        val expected = null

        // When
        val actual = corin.rowsOf("Spellbook")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell learned for the story only that its book holds past the four prepared is not on the sheet, which lists the four`() {
        // Given
        val book = listOf(MAGIC_MISSILE, SHIELD, SLEEP, THUNDERWAVE, CHARM_PERSON).map { spells(it) }
        val corin = corinAtTheRoadside().withBuild(buildOf(levels = listOf(level(BOOK_WIZARD, *book.toTypedArray()))).built())
        val expected = 4

        // When
        val actual = THE_VIEW.party(corin).first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Spells" }
            .rows.size

        // Then
        assertEquals(expected, actual)
    }
}
