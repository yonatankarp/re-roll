package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CHARM_PERSON
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.FIREBALL
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HIDEOUS_LAUGHTER
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SCORCHING_RAY
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard's spellbook: the spells it learns at its levels, of which it prepares, and casts, the first so many its
// Prepared Spells column gives at its wizard level.

/** A wizard keeping its spellbook, with a list long enough to fill a book at its first levels. */
private val BOOK_WIZARD = characterClass(
    "srd52:class/wizard", spellcasting = WIZARD.spellcastingAbility, spellbook = WIZARD_SPELLBOOK,
    spellList = listOf(
        FIRE_BOLT, MAGE_ARMOR, MAGIC_MISSILE, SHIELD, SLEEP, THUNDERWAVE, HIDEOUS_LAUGHTER, ACID_ARROW, SCORCHING_RAY,
        FIREBALL, CHARM_PERSON,
    ),
)

/** The six level 1 spells a new wizard writes in its book, in the order learned. */
private val FIRST_BOOK = listOf(MAGIC_MISSILE, SHIELD, SLEEP, MAGE_ARMOR, THUNDERWAVE, HIDEOUS_LAUGHTER)

private fun aWizard(vararg levels: CharacterBuild.LevelEntry) = buildOf(levels = levels.toList()).built()

private fun firstWizardLevel() = level(BOOK_WIZARD, *FIRST_BOOK.map { spells(it) }.toTypedArray())

class SpellbookTest {
    @Test
    fun `a new wizard's book holds the six spells it learned`() {
        // Given
        val expected = FIRST_BOOK.map { it.id }

        // When
        val actual = aWizard(firstWizardLevel()).bookOf(BOOK_WIZARD).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new wizard casts only the first four spells of its book`() {
        // Given
        val expected = FIRST_BOOK.take(4).map { it.id }

        // When
        val actual = aWizard(firstWizardLevel()).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 2 wizard casts five of the eight spells in its book`() {
        // Given
        val second = level(BOOK_WIZARD, spells(ACID_ARROW), spells(SCORCHING_RAY))
        val expected = FIRST_BOOK.take(5).map { it.id }

        // When
        val actual = aWizard(firstWizardLevel(), second).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard spell learned at level 1 past the six of the book stays prepared`() {
        // Given
        val seventh = level(BOOK_WIZARD, *(FIRST_BOOK + ACID_ARROW).map { spells(it) }.toTypedArray())
        val expected = (FIRST_BOOK.take(4) + ACID_ARROW).map { it.id }

        // When
        val actual = aWizard(seventh).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the book grows by two at level 2, so a third spell learned there stays outside it`() {
        // Given
        val second = level(BOOK_WIZARD, spells(ACID_ARROW), spells(SCORCHING_RAY), spells(FIREBALL))
        val expected = (FIRST_BOOK + ACID_ARROW + SCORCHING_RAY).map { it.id }

        // When
        val actual = aWizard(firstWizardLevel(), second).bookOf(BOOK_WIZARD).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip learned beside the book is cast and isn't written in it`() {
        // Given
        val first = level(BOOK_WIZARD, spells(FIRE_BOLT), *FIRST_BOOK.map { spells(it) }.toTypedArray())
        val expected = (listOf(FIRE_BOLT) + FIRST_BOOK.take(4)).map { it.id }

        // When
        val actual = aWizard(first).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell off the wizard's list learned at a wizard level stays outside the book and is cast`() {
        // Given
        val first = level(BOOK_WIZARD, spells(CURE_WOUNDS), *FIRST_BOOK.map { spells(it) }.toTypedArray())
        val expected = (listOf(CURE_WOUNDS) + FIRST_BOOK.take(4)).map { it.id }

        // When
        val actual = aWizard(first).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard that learned four spells at level 1 casts all four`() {
        // Given
        val first = level(BOOK_WIZARD, *FIRST_BOOK.take(4).map { spells(it) }.toTypedArray())
        val expected = FIRST_BOOK.take(4).map { it.id }

        // When
        val actual = aWizard(first).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard gone on as a cleric prepares by its wizard level and casts every cleric spell`() {
        // Given
        val cleric = listOf(level(CLERIC, spells(BLESS)), level(CLERIC, spells(CURE_WOUNDS)))
        val expected = (FIRST_BOOK.take(4) + BLESS + CURE_WOUNDS).map { it.id }

        // When
        val actual = aWizard(firstWizardLevel(), *cleric.toTypedArray()).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric gone on as a wizard casts its cleric spell and the first four of its book`() {
        // Given
        val expected = (listOf(BLESS) + FIRST_BOOK.take(4)).map { it.id }

        // When
        val actual = aWizard(level(CLERIC, spells(BLESS)), firstWizardLevel()).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class keeping no spellbook casts every spell it learned`() {
        // Given
        val first = level(CLERIC, *(FIRST_BOOK + BLESS).map { spells(it) }.toTypedArray())
        val expected = (FIRST_BOOK + BLESS).map { it.id }

        // When
        val actual = aWizard(first).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell learned for the story only among the first four of the book is prepared in place of one cast`() {
        // Given
        val book = listOf(MAGIC_MISSILE, CHARM_PERSON, SHIELD, SLEEP, MAGE_ARMOR, THUNDERWAVE)
        val expected = listOf(MAGIC_MISSILE, SHIELD, SLEEP).map { it.id }

        // When
        val actual = aWizard(level(BOOK_WIZARD, *book.map { spells(it) }.toTypedArray())).spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell learned for the story only past the first four of the book is not prepared`() {
        // Given
        val book = FIRST_BOOK.take(5) + CHARM_PERSON
        val expected = setOf(THUNDERWAVE.id, CHARM_PERSON.id)

        // When
        val actual = aWizard(level(BOOK_WIZARD, *book.map { spells(it) }.toTypedArray())).unprepared

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard that chose what to prepare casts those spells of its book, in the order learned`() {
        // Given
        val chosen = listOf(THUNDERWAVE, SLEEP, MAGIC_MISSILE, SHIELD).map { it.id }
        val expected = listOf(MAGIC_MISSILE, SHIELD, SLEEP, THUNDERWAVE).map { it.id }

        // When
        val actual = aWizard(firstWizardLevel()).spellsWith(chosen).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells of its book a wizard did not choose to prepare are those it has not prepared`() {
        // Given
        val chosen = listOf(MAGIC_MISSILE, SHIELD, SLEEP, THUNDERWAVE).map { it.id }
        val expected = setOf(MAGE_ARMOR, HIDEOUS_LAUGHTER).map { it.id }.toSet()

        // When
        val actual = aWizard(firstWizardLevel()).unpreparedWith(chosen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard that has not chosen prepares the first four of its book`() {
        // Given
        val expected = FIRST_BOOK.take(4).map { it.id }

        // When
        val actual = aWizard(firstWizardLevel()).preparedWith(null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard that chose the spells it prepares by default casts the same as one that has not chosen`() {
        // Given
        val wizard = aWizard(firstWizardLevel())
        val expected = wizard.spells

        // When
        val actual = wizard.spellsWith(wizard.preparedWith(null))

        // Then
        assertEquals(expected, actual)
    }
}
