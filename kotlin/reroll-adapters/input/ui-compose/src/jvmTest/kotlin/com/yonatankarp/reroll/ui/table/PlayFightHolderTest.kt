package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.ROAD_MAP
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The game screen's holder in the fight on the road as the old game recorded it: the fight it shows, and the battle
// map and tokens it reads for the board.
class PlayFightHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunStandingAt(start: Session, gallery: Gallery = Gallery()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), pictures = theGallery(gallery)), table, worker)
            .also { table.advanceUntilIdle() }

    @Test
    fun `the page shows the fight the session shows`() {
        // Given
        val expected = RecordedView.of("combat-first-turn").combat

        // When
        val actual = aRunStandingAt(aWalkInTheFight()).screen.value.page?.combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road map and the goblins tokens are read for the board`() {
        // Given
        val expected = setOf(ROAD_MAP, WARRIOR_TOKEN, CHIEF_TOKEN)

        // When
        val actual = aRunStandingAt(aWalkInTheFight()).screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token the gallery has no picture for is left out so it shows its initial`() {
        // Given
        val expected = setOf(ROAD_MAP, WARRIOR_TOKEN)

        // When
        val actual = aRunStandingAt(aWalkInTheFight(), Gallery(lost = setOf(CHIEF_TOKEN))).screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no fight reads nothing for a board`() {
        // Given
        val expected = emptySet<Any>()

        // When
        val actual = aRunStandingAt(aWalkAtTheCamp()).screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }
}
