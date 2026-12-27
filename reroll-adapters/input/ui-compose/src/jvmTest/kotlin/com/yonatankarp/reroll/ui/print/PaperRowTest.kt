package com.yonatankarp.reroll.ui.print

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_AT_CAMP
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// What Corin Vale's sheet offers of paper in the party's drawer, where the official sheet is kept and where it is not.
@OptIn(ExperimentalTestApi::class)
class PaperRowTest {
    private val corin: Sheet = THE_PARTY_AT_CAMP.first()

    @Test
    fun `the official sheet is not offered when the content folder does not hold it`() = inADesktopWindow {
        // Given
        setContent { PaperRow(Paper(), corin, PaperWay.PrintOrSave, WidthClass.Desktop, {}, {}, {}) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(FILL_OFFICIAL).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `filling the official sheet fills it from the sheet shown`() = inADesktopWindow {
        // Given
        val filled = mutableListOf<Sheet>()
        setContent { PaperRow(Paper(official = true), corin, PaperWay.PrintOrSave, WidthClass.Desktop, {}, {}, { filled.add(it) }) }
        val expected = listOf(corin)

        // When
        onNodeWithText(FILL_OFFICIAL).performClick()
        waitForIdle()
        val actual = filled

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a phone goes straight to its share or print sheet with the sheet shown`() = onAPhone {
        // Given
        val printed = mutableListOf<Sheet>()
        setContent { PaperRow(Paper(), corin, PaperWay.ShareOrPrint, WidthClass.Phone, {}, { printed.add(it) }, {}) }
        val expected = listOf(corin)

        // When
        onNodeWithText(PaperWay.ShareOrPrint.label).performClick()
        waitForIdle()
        val actual = printed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is printed again while a sheet is being put on paper`() = inADesktopWindow {
        // Given
        val printed = mutableListOf<Sheet>()
        setContent { PaperRow(Paper(working = true), corin, PaperWay.PrintOrSave, WidthClass.Desktop, {}, { printed.add(it) }, {}) }
        val expected = emptyList<Sheet>()

        // When
        onNodeWithText(PaperWay.PrintOrSave.label).performClick()
        waitForIdle()
        val actual = printed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the official sheet is looked for as the row is shown`() = inADesktopWindow {
        // Given
        var looks = 0
        setContent { PaperRow(Paper(), corin, PaperWay.PrintOrSave, WidthClass.Desktop, { looks++ }, {}, {}) }
        val expected = 1

        // When
        waitForIdle()
        val actual = looks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the print button reads out whose sheet it prints`() = inADesktopWindow {
        // Given
        setContent { PaperRow(Paper(), corin, PaperWay.PrintOrSave, WidthClass.Desktop, {}, {}, {}) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription("Print or save Corin Vale's sheet as a PDF").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
