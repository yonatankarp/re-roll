package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_AT_CAMP
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_IN_A_FIGHT
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aPrintedPage
import com.yonatankarp.reroll.ui.fixtures.corinsPrintout
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.onAPrintedPage
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.print.Paper
import com.yonatankarp.reroll.ui.print.PaperRow
import com.yonatankarp.reroll.ui.print.PaperWay
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test

/**
 * Putting a sheet on paper as pictures: the party's drawer offering to print Corin Vale's sheet, at a desktop's 1280 by
 * 800 and a phone's 400 by 860, where the official sheet is kept and where it is not, and where printing failed; and
 * Corin's sheet as it is printed, each of its A4 pages two pixels to a point. Each is compared with its committed
 * picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class PrintPicturesTest {
    private val theParty = theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = THE_PARTY_IN_A_FIGHT)), open = PlayScreen.Open.Party)
    private val corin: Sheet = THE_PARTY_AT_CAMP.first()

    private fun paper(state: Paper, way: PaperWay, width: WidthClass): @androidx.compose.runtime.Composable (Sheet) -> Unit =
        { sheet -> PaperRow(state, sheet, way, width, {}, {}, {}) }

    @Test
    fun `printing a sheet on a desktop`() = inADesktopWindow {
        // Given
        val expected = "print-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty, paper = paper(Paper(), PaperWay.PrintOrSave, WidthClass.Desktop)) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `printing a sheet on a phone`() = onAPhone {
        // Given
        val expected = "print-phone"

        // When
        setContent {
            Box(Modifier.fillMaxSize().paper()) {
                aPlay(theParty, width = WidthClass.Phone, paper = paper(Paper(), PaperWay.ShareOrPrint, WidthClass.Phone))
            }
        }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the official sheet offered on a desktop`() = inADesktopWindow {
        // Given
        val expected = "print-official-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty, paper = paper(Paper(official = true), PaperWay.PrintOrSave, WidthClass.Desktop)) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the official sheet offered on a phone`() = onAPhone {
        // Given
        val expected = "print-official-phone"

        // When
        setContent {
            Box(Modifier.fillMaxSize().paper()) {
                aPlay(theParty, width = WidthClass.Phone, paper = paper(Paper(official = true), PaperWay.ShareOrPrint, WidthClass.Phone))
            }
        }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a sheet that could not be printed on a desktop`() = inADesktopWindow {
        // Given
        val failed = Paper(official = true, notice = Notice("The sheet couldn't be printed.", listOf("No viewer opens PDF files.")))
        val expected = "print-failed-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty, paper = paper(failed, PaperWay.PrintOrSave, WidthClass.Desktop)) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a printed sheet's first page`() = onAPrintedPage {
        // Given
        val expected = "print-page-1"

        // When
        setContent { aPrintedPage(corinsPrintout(), page = 0) }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a printed sheet's second page`() = onAPrintedPage {
        // Given
        val expected = "print-page-2"

        // When
        setContent { aPrintedPage(corinsPrintout(), page = 1) }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
