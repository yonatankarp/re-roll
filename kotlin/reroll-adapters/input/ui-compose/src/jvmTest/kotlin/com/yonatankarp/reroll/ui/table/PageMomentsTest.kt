package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.CARRYING_ON
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheFind
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import kotlin.test.Test
import kotlin.test.assertEquals

// The page at the rule system's moments: a find above the choices, Tam's stall and a level's choice in their place.
class PageMomentsTest {
    @Test
    fun `a find keeps its choices numbered beside its card`() {
        // Given
        val walk = aWalkAtTheFind()
        val expected = listOf(CARRYING_ON)

        // When
        val actual = Page.of(walk).numbered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stall numbers none of the choices so the number keys pick nothing beside it`() {
        // Given
        val walk = aWalkAtTamsStall()
        val expected = emptyList<ChoiceGroup.Choice>()

        // When
        val actual = Page.of(walk).numbered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware pressed on a stall is the choice that gives its option`() {
        // Given
        val dagger = Option.Id("buy:srd52:item/dagger")
        val expected = ChoiceGroup.Choice(dagger, "Buy Dagger", null)

        // When
        val actual = Page.of(aWalkAtTamsStall()).choiceOf(dagger)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option the page's choices do not give is no choice`() {
        // Given
        val potion = Option.Id("buy:srd52:item/potion-of-healing")
        val expected: ChoiceGroup.Choice? = null

        // When
        val actual = Page.of(aWalkAtTamsStall()).choiceOf(potion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's choice numbers none of its picks yet offers each`() {
        // Given
        val walk = aWalkAtTheLevel()
        val picks = listOf("Arcana", "History", "Investigation")
        val expected = emptyList<ChoiceGroup.Choice>() to picks.map { true }

        // When
        val page = Page.of(walk)
        val actual = page.numbered to picks.map { label -> page.offers(ChoiceGroup.Choice(Option.Id(label.lowercase()), label, null)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice giving a ware's option under another label is not offered`() {
        // Given
        val expected = false

        // When
        val actual = Page.of(aWalkAtTamsStall()).offers(ChoiceGroup.Choice(Option.Id("buy:srd52:item/dagger"), "Take the dagger", null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of another page is not offered on a stall`() {
        // Given
        val expected = false

        // When
        val actual = Page.of(aWalkAtTamsStall()).offers(CARRYING_ON)

        // Then
        assertEquals(expected, actual)
    }
}
