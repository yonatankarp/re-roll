package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_ANSWER_TAKEN
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheFind
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevelPicked
import com.yonatankarp.reroll.ui.fixtures.aWalkFrom
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheShortRest
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.theLevelBeingPicked
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import kotlin.test.Test
import kotlin.test.assertEquals

// What the decision waited on asks, heading the page's choices where nothing else on the page says it.
class PagePromptTest {
    @Test
    fun `the rule system's decision is asked over its choices`() {
        // Given
        val expected = RecordedView.of("short-rest").decision.prompt

        // When
        val actual = Page.of(aWalkInTheShortRest()).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene's own decision asks nothing over its choices, since it asks the scene's words`() {
        // Given
        val expected: String? = null

        // When
        val actual = Page.of(aWalkOnTheOldRoad()).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a find's card stands in for what its decision asks`() {
        // Given
        val expected: String? = null

        // When
        val actual = Page.of(aWalkAtTheFind()).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stall stands in for what its decision asks`() {
        // Given
        val expected: String? = null

        // When
        val actual = Page.of(aWalkAtTamsStall()).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is asked over its actions`() {
        // Given
        val expected = RecordedView.of("combat-first-turn").decision.prompt

        // When
        val actual = theOldRoadOn(Page.of(aWalkInTheFight())).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is not asked while the board plays what the last answer brought about`() {
        // Given
        val turn = aWalkFrom("combat-first-turn", "combat-struck").walkedTo(THE_ANSWER_TAKEN)
        val screen = theOldRoadOn(Page.of(turn)).copy(cues = RecordedView.of("combat-struck").cues)
        val expected: String? = null

        // When
        val actual = screen.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is asked once the board has played what the last answer brought about`() {
        // Given
        val turn = aWalkFrom("combat-first-turn", "combat-struck").walkedTo(THE_ANSWER_TAKEN)
        val screen = theOldRoadOn(Page.of(turn))
        val expected = RecordedView.of("combat-struck").decision.prompt

        // When
        val actual = screen.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's pick is asked beside the card that tells of the level`() {
        // Given
        val expected = RecordedView.of("level-up-spell").decision.prompt

        // When
        val actual = Page.of(aWalkAtTheLevelPicked(theLevelBeingPicked("a spell"), "level-up-spell")).prompt

        // Then
        assertEquals(expected, actual)
    }
}
