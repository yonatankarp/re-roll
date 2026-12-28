package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.A_GOBLIN_STRIKES
import com.yonatankarp.reroll.ui.fixtures.DUCK_INTO_THE_DITCH
import com.yonatankarp.reroll.ui.fixtures.LOOSE_AN_ARROW
import com.yonatankarp.reroll.ui.fixtures.RUN_FOR_IT
import com.yonatankarp.reroll.ui.fixtures.STAND_FIRM
import com.yonatankarp.reroll.ui.fixtures.SWING_THE_BLADE
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_STOPS
import com.yonatankarp.reroll.ui.fixtures.aWalkChangingGear
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.aWalkThroughTheQuietHouse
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
    fun `a page of a scene that reads as nothing with nothing told has no lines`() {
        // Given
        val expected = emptyList<Line>()

        // When
        val actual = Page.of(aWalkThroughTheQuietHouse()).lines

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

    @Test
    fun `a page holds the rolls the newest answer's first, each answer's in the order rolled, an answer that rolled nothing left out`() {
        // Given
        val walk = aWalkOnTheOldRoad(at = "fight").copy(rolls = listOf(emptyList(), listOf(LOOKING_OUT), emptyList(), listOf(AN_ARROW_HITS, THE_GOBLIN_HURT)))
        val expected = listOf(listOf(AN_ARROW_HITS, THE_GOBLIN_HURT), listOf(LOOKING_OUT))

        // When
        val actual = Page.of(walk).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page keeps the newest hundred rolls for the journal, cutting the oldest answer's oldest rolls`() {
        // Given
        val arrows = List(60) { Roll("Ash", "Shortbow $it", "12 + 4 = 16 vs AC 15", Roll.Outcome.Success) }
        val blades = List(60) { Roll("Ash", "Scimitar $it", "9 + 4 = 13 vs AC 15", Roll.Outcome.Failure) }
        val walk = aWalkOnTheOldRoad(at = "fight").copy(rolls = listOf(arrows, blades))
        val expected = listOf(blades, arrows.drop(20))

        // When
        val actual = Page.of(walk).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page keeps every roll of a run that made a hundred`() {
        // Given
        val arrows = List(40) { Roll("Ash", "Shortbow $it", "12 + 4 = 16 vs AC 15", Roll.Outcome.Success) }
        val blades = List(60) { Roll("Ash", "Scimitar $it", "9 + 4 = 13 vs AC 15", Roll.Outcome.Failure) }
        val walk = aWalkOnTheOldRoad(at = "fight").copy(rolls = listOf(arrows, blades))
        val expected = listOf(blades, arrows)

        // When
        val actual = Page.of(walk).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page offers the answers the party's rows offer, in the order drawn, and not those only shown`() {
        // Given
        val expected = listOf(
            Sheet.Answer(Option.Id("stow:srd52:item/shortbow"), "Stow", "Change gear between choices, outside a fight", offered = true),
            Sheet.Answer(Option.Id("attune:srd52:item/ring-of-protection"), "Attune", "Attune where the party can rest", offered = true),
        )

        // When
        val actual = Page.of(aWalkChangingGear()).offered

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val LOOKING_OUT = Roll("Ash", "Perception check", "11 + 3 = 14 vs DC 12", Roll.Outcome.Success)
        val AN_ARROW_HITS = Roll("Ash", "Shortbow → Goblin", "15 + 4 = 19 vs AC 15", Roll.Outcome.Success)
        val THE_GOBLIN_HURT = Roll("Goblin", "Damage taken", "6 piercing", Roll.Outcome.None)
    }
}
