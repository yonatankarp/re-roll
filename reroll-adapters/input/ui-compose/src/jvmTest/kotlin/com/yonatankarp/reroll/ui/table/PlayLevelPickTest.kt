package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.SentUp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevelPicked
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Where the "Level up!" card stands while the player picks: on a desktop in the party's place under the painting, the
// picks on the right page; on a phone above the picks, as its mock has it.
/** What the first of the party under the painting is read out as: their name and their first figure by its label. */
private val PARTY_ROW: String = aWalkAtTheLevel().party.first().let { "${it.title}, $YOURS, ${it.summary.first().label} ${it.summary.first().value}" }

@OptIn(ExperimentalTestApi::class)
class PlayLevelPickTest {
    private fun ComposeUiTest.showing(walk: Session, width: WidthClass) = setContent {
        BookTheme { Play(theOldRoadOn(Page.of(walk)), width, SentUp(onChoose = {}, onEndHere = {}, onPlayAgain = {}, onParty = {}, onClose = {}), onMenu = {}) }
    }

    @Test
    fun `on a desktop the card is on the left page, beside the picks`() = inADesktopWindow {
        // Given
        showing(aWalkAtTheLevelPicked(), WidthClass.Desktop)
        waitForIdle()

        // When
        val card = boundsOf("Level up!")
        val pick = boundsOf("Investigation")

        // Then
        assertTrue(card.right < pick.left, "The card ended at ${card.right} and the pick began at ${pick.left}")
    }

    @Test
    fun `on a desktop the card takes the party row's place and is drawn once`() = inADesktopWindow {
        // Given
        showing(aWalkAtTheLevelPicked(), WidthClass.Desktop)
        waitForIdle()
        val expected = 1

        // When
        val actual = onAllNodesWithText("Level up!").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the party row gives way to the card while the level is picked`() = inADesktopWindow {
        // Given
        showing(aWalkAtTheLevelPicked(), WidthClass.Desktop)
        waitForIdle()
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription(PARTY_ROW).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the party row stands under the painting at a pick with no card`() = inADesktopWindow {
        // Given
        showing(aWalkAtTheLevel(), WidthClass.Desktop)
        waitForIdle()

        // When
        val actual = onAllNodesWithContentDescription(PARTY_ROW).fetchSemanticsNodes().size

        // Then
        assertTrue(actual > 0, "No one of the party was under the painting")
    }

    @Test
    fun `on a phone the card stands above the picks`() = onAPhone {
        // Given
        showing(aWalkAtTheLevelPicked(), WidthClass.Phone)
        waitForIdle()

        // When
        val card = boundsOf("Level up!")
        val pick = boundsOf("Arcana")

        // Then
        assertTrue(card.bottom < pick.top, "The card's title was at ${card.bottom} and the first pick at ${pick.top}")
    }
}
