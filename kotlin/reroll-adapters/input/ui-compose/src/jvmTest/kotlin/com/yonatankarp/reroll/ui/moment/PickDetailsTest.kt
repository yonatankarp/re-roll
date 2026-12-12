package com.yonatankarp.reroll.ui.moment

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell gained at a level, as recorded, in its drawer: all there is to it, and choosing it from there.
@OptIn(ExperimentalTestApi::class)
class PickDetailsTest {
    private val burningHands: Creation.Choice = RecordedView.of("level-up-spell").creation.choices.first { it.label == "Burning Hands" }

    private fun ComposeUiTest.itsDetails(onPick: (Option.Id) -> Unit = {}, onClose: () -> Unit = {}) =
        setContent { BookTheme { PickDetails(burningHands, WidthClass.Desktop, onPick, onClose) } }

    @Test
    fun `the drawer shows the pick's line and all there is to say of it`() = inADesktopWindow {
        // Given
        itsDetails()
        val said = listOf("Level 1 evocation · Action · Self", requireNotNull(burningHands.detail))
        val expected = said.associateWith { 1 }

        // When
        val actual = said.associateWith { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing from the drawer gives the pick's option`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        itsDetails(onPick = { given += it })
        val expected = listOf(burningHands.option)

        // When
        onNodeWithText("Choose Burning Hands").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `close puts the drawer away choosing nothing`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        var closed = 0
        itsDetails(onPick = { given += it }, onClose = { closed++ })
        val expected = emptyList<Option.Id>() to 1

        // When
        onNodeWithContentDescription("Close").performClick()
        val actual = given to closed

        // Then
        assertEquals(expected, actual)
    }
}
