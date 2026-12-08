package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.A_GOBLIN_STRIKES
import com.yonatankarp.reroll.ui.fixtures.DUCK_INTO_THE_DITCH
import com.yonatankarp.reroll.ui.fixtures.LOOSE_AN_ARROW
import com.yonatankarp.reroll.ui.fixtures.RUN_FOR_IT
import com.yonatankarp.reroll.ui.fixtures.STAND_FIRM
import com.yonatankarp.reroll.ui.fixtures.SWING_THE_BLADE
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_STOPS
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PageTest {
    @Test
    fun `a page reads the lines the session told in order`() {
        // Given
        val expected = listOf(Line(Line.Kind.Scene, THE_AMBUSH_READS), Line(Line.Kind.Event, A_GOBLIN_STRIKES))

        // When
        val actual = Page.of(aWalkOnTheOldRoad(at = "fight")).lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page whose session told no scene reads the scene it stands in first`() {
        // Given
        val struck = THE_ROAD_STOPS.getValue("fight").copy(lines = listOf(Line(Line.Kind.Event, A_GOBLIN_STRIKES)))
        val walk = aWalkOnTheOldRoad(at = "fight").copy(stops = THE_ROAD_STOPS + ("fight" to struck))
        val expected = listOf(Line(Line.Kind.Scene, THE_AMBUSH_READS), Line(Line.Kind.Event, A_GOBLIN_STRIKES))

        // When
        val actual = Page.of(walk).lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the choices are numbered in the order drawn across their groups`() {
        // Given
        val expected = listOf(LOOSE_AN_ARROW, SWING_THE_BLADE, DUCK_INTO_THE_DITCH, STAND_FIRM, RUN_FOR_IT)

        // When
        val actual = Page.of(aWalkOnTheOldRoad(at = "fight")).numbered.map(ChoiceGroup.Choice::option)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page of a story under way has no closing`() {
        // Given
        val page = Page.of(aWalkOnTheOldRoad(at = "fight"))

        // When
        val actual = page.closing

        // Then
        assertNull(actual)
    }

    @Test
    fun `a page of an ending is closed by the ending's title`() {
        // Given
        val expected = Closing("The Road Is Safe", null)

        // When
        val actual = Page.of(aWalkOnTheOldRoad(at = "safe-road")).closing

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page keeps the story's newest five hundred lines for the journal`() {
        // Given
        val past = List(600) { Line(Line.Kind.Scene, "Mile $it of the old road goes by.") }
        val walk = aWalkOnTheOldRoad(at = "fight").copy(past = past)
        val expected = past.drop(102) + walk.lines

        // When
        val actual = Page.of(walk).story

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page holds the leads the session found for the journal`() {
        // Given
        val walk = aWalkOnTheOldRoad(at = "fight")
        val expected = walk.leads

        // When
        val actual = Page.of(walk).leads

        // Then
        assertEquals(expected, actual)
    }
}
