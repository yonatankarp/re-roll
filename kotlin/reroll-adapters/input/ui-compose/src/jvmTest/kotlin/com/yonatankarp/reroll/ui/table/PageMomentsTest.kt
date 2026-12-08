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
        val walk = aWalkAtTamsStall().copy(stops = aWalkAtTheFind().stops)
        val expected = emptyList<ChoiceGroup.Choice>()

        // When
        val actual = Page.of(walk).numbered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stall answers each ware that can be traded and its way out but not the potion the purse is short for`() {
        // Given
        val walk = aWalkAtTamsStall()
        val expected = setOf(
            "buy:srd52:item/dagger", "buy:srd52:item/shortsword", "buy:srd52:item/shortbow", "buy:srd52:item/leather-armor",
            "buy:srd52:item/shield", "sell:srd52:item/shortbow", "sell:srd52:item/potion-of-healing", "sell:srd52:item/scale-mail",
            "leave",
        ).map(Option::Id).toSet()

        // When
        val actual = Page.of(walk).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's choice numbers none of the choices and answers each of its picks`() {
        // Given
        val walk = aWalkAtTheLevel().copy(stops = aWalkAtTheFind().stops)
        val expected = emptyList<ChoiceGroup.Choice>() to listOf("arcana", "history", "investigation").map(Option::Id).toSet()

        // When
        val page = Page.of(walk)
        val actual = page.numbered to page.answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page with neither stall nor level's choice answers nothing outside its choices`() {
        // Given
        val walk = aWalkAtTheFind()
        val expected = emptySet<Option.Id>()

        // When
        val actual = Page.of(walk).answers

        // Then
        assertEquals(expected, actual)
    }
}
