package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theClassStepPictured
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.fixtures.theWaysInWithAPortrait
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

// The portraits of the ready heroes behind the ways in are read with the page's pieces, before any hero is chosen; ways
// in with none read none.
class ReadyHeroPiecesTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun piecesWhileMaking(creation: Creation): Set<Any> {
        val start = aWalkOnTheOldRoad(party = emptyList()).copy(creation = creation)
        return playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), WatchedAnswers(), pictures = theGallery(Gallery())), table, worker)
            .also { table.advanceUntilIdle() }.screen.value.pieces.keys
    }

    @Test
    fun `a ready hero's portrait is read with the ways in`() {
        // Given
        val expected = setOf<Any>(WARRIOR_TOKEN)

        // When
        val actual = piecesWhileMaking(theWaysInWithAPortrait(WARRIOR_TOKEN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ways in with no portrait read none`() {
        // Given
        val expected = emptySet<Any>()

        // When
        val actual = piecesWhileMaking(RecordedView.of("creation-ways-in").creation)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero being made and a class card are read with their pictures`() {
        // Given
        val expected = setOf<Any>(WARRIOR_TOKEN, CHIEF_TOKEN)

        // When
        val actual = piecesWhileMaking(theClassStepPictured(card = WARRIOR_TOKEN, hero = CHIEF_TOKEN))

        // Then
        assertEquals(expected, actual)
    }
}
