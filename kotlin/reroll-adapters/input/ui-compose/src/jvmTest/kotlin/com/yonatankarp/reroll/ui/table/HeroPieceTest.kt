package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.ui.fixtures.Gallery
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The hero being made has its picture read with the page's pieces.
class HeroPieceTest {
    @Test
    fun `the hero being made has its picture read with the page`() {
        // Given
        val table = TestScope()
        val worker = StandardTestDispatcher(table.testScheduler)
        val start = aWalkOnTheOldRoad(party = emptyList()).copy(creation = theClassStepPictured(hero = WARRIOR_TOKEN))
        val expected = setOf(WARRIOR_TOKEN)

        // When
        val actual = playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), WatchedAnswers(), pictures = theGallery(Gallery())), table, worker)
            .also { table.advanceUntilIdle() }.screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }
}
