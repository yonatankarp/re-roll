package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.ASH
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.WREN
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

// The party's portraits, their sheets' pictures, are read with the page's pieces and reach the bar's medallion; a
// party with no pictures reads none, and the bar's medallion keeps its initial.
class PartyPortraitsTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val pictured = Sheet(ASH.actor, ASH.title, ASH.subtitle, ASH.summary, ASH.tags, picture = WARRIOR_TOKEN)

    private fun screenWith(party: List<Sheet>, gallery: Gallery = Gallery()): PlayScreen {
        val start = aWalkOnTheOldRoad(party = party)
        return playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), WatchedAnswers(), pictures = theGallery(gallery)), table, worker)
            .also { table.advanceUntilIdle() }.screen.value
    }

    @Test
    fun `a party member's picture is read with the page`() {
        // Given
        val expected = setOf(WARRIOR_TOKEN)

        // When
        val actual = screenWith(listOf(pictured, WREN)).pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's picture, read, is the bar's portrait`() {
        // Given
        val screen = screenWith(listOf(pictured, WREN))
        val expected = screen.pieces.getValue(WARRIOR_TOKEN)

        // When
        val actual = screen.bar(PressedOnTheBar()) {}.portrait

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `a party with no pictures reads none, and the bar has no portrait`() {
        // Given
        val expected: Pair<Set<Any>, Any?> = emptySet<Any>() to null

        // When
        val screen = screenWith(listOf(ASH, WREN))
        val actual: Pair<Set<Any>, Any?> = screen.pieces.keys to screen.bar(PressedOnTheBar()) {}.portrait

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture the gallery cannot find leaves the bar's medallion its initial`() {
        // Given
        val expected: Any? = null

        // When
        val actual: Any? = screenWith(listOf(pictured, WREN), Gallery(lost = setOf(WARRIOR_TOKEN))).bar(PressedOnTheBar()) {}.portrait

        // Then
        assertEquals(expected, actual)
    }
}
