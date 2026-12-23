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
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.choice.corinAtTheRoadside
import com.yonatankarp.reroll.dnd.view.choice.withBuild
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard's sheet lists the spells it prepares from its spellbook, and none it only keeps in the book: Corin Vale at
// the roadside, a new wizard whose book holds the four spells it prepares and one more learned for the story only.

/** The wizard keeping its spellbook, with Thunderwave and Charm Person on its list. */
private val BOOK_WIZARD = characterClass(
    "srd52:class/wizard", levels = WIZARD.levels, spellcasting = WIZARD.spellcastingAbility, spellbook = WIZARD_SPELLBOOK,
    spellList = WIZARD.spellList + THUNDERWAVE + CHARM_PERSON,
)

class SpellbookRowsTest {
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
