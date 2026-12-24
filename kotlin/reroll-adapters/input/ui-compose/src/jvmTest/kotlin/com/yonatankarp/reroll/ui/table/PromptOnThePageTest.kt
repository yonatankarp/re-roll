package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.CHANGING_PREPARED
import com.yonatankarp.reroll.ui.fixtures.PREPARING_FROM_THE_BOOK
import com.yonatankarp.reroll.ui.fixtures.PREPARING_IN_PLACE
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkAskingToChange
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheSpellbook
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheShortRest
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// What the decision waited on asks, drawn once over its choices where a screen reader reads it, on a desktop's page and
// panel and on a phone's page and sheet.
@OptIn(ExperimentalTestApi::class)
class PromptOnThePageTest {
    @Test
    fun `a level's choice is asked over its picks on a desktop`() = inADesktopWindow {
        // Given
        val prompt = RecordedView.of("level-up-skill").decision.prompt
        val expected = 1
        setContent { aPlay(theOldRoadOn(Page.of(aWalkAtTheLevel())), WidthClass.Desktop) }

        // When
        val actual = onAllNodesWithText(prompt).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the short rest is asked over its choices on a phone`() = onAPhone {
        // Given
        val prompt = RecordedView.of("short-rest").decision.prompt
        val expected = 1
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheShortRest())), WidthClass.Phone) }

        // When
        val actual = onAllNodesWithText(prompt).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is asked over the actions in the panel beside the board on a desktop`() = inADesktopWindow {
        // Given
        val prompt = RecordedView.of("combat-first-turn").decision.prompt
        val expected = 1
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight())), WidthClass.Desktop) }

        // When
        val actual = onAllNodesWithText(prompt).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is asked over the actions on the sheet under the board on a phone`() = onAPhone {
        // Given
        val prompt = RecordedView.of("combat-first-turn").decision.prompt
        val expected = 1
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight())), WidthClass.Phone) }

        // When
        val actual = onAllNodesWithText(prompt).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is not asked while the board plays what the last answer brought about`() = inADesktopWindow {
        // Given
        val screen = theOldRoadOn(Page.of(aWalkInTheFight())).copy(cues = RecordedView.of("combat-struck").cues)
        val prompt = RecordedView.of("combat-first-turn").decision.prompt
        val expected = 0
        setContent { aPlay(screen, WidthClass.Desktop) }

        // When
        val actual = onAllNodesWithText(prompt).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell prepared in place of another is asked by the words under the Spellbook heading alone`() = inADesktopWindow {
        // Given
        val expected = listOf(0, 1)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkAtTheSpellbook())), WidthClass.Desktop) }

        // When
        val actual = listOf(PREPARING_FROM_THE_BOOK, PREPARING_IN_PLACE).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whether to change the prepared spells is asked under the long rest's card on a phone`() = onAPhone {
        // Given
        val expected = 1
        setContent { aPlay(theOldRoadOn(Page.of(aWalkAskingToChange())), WidthClass.Phone) }

        // When
        val actual = onAllNodesWithText(CHANGING_PREPARED).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whether to change the prepared spells is asked under the long rest's card on a desktop`() = inADesktopWindow {
        // Given
        val expected = 1
        setContent { aPlay(theOldRoadOn(Page.of(aWalkAskingToChange())), WidthClass.Desktop) }

        // When
        val actual = onAllNodesWithText(CHANGING_PREPARED).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
