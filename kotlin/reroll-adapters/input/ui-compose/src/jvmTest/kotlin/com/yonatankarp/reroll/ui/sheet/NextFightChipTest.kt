package com.yonatankarp.reroll.ui.sheet

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_AFRAID_AT_CAMP
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_AT_CAMP
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.RIBBON_MARK
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// A condition the story left for the next fight, on the party's sheets at the goblins' camp: a muted chip on the sheet
// of each member it waits for, and a dot on their ribbon.
@OptIn(ExperimentalTestApi::class)
class NextFightChipTest {
    private fun theParty(party: List<Sheet>) = theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = party)), open = PlayScreen.Open.Party)

    private val tabs = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Test
    fun `the sheet of a member a fear waits for draws its chip`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_AFRAID_AT_CAMP)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(CHIP).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet with nothing waiting draws no chip`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_AT_CAMP)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(CHIP, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the chip is drawn whole inside the window`() = onAPhone {
        // Given
        setContent { aPlay(theParty(THE_PARTY_AFRAID_AT_CAMP), width = WidthClass.Phone) }
        val window = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()

        // When
        val chip = onNodeWithText(CHIP).getUnclippedBoundsInRoot()

        // Then
        assertTrue(chip.left >= window.left && chip.right <= window.right, "$chip in $window")
    }

    @Test
    fun `each member a fear waits for has a dot on their ribbon, and no other`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_AFRAID_AT_CAMP)) }
        val expected = 2

        // When
        val actual = onAllNodes(hasTestTag(RIBBON_MARK), useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party with nothing waiting has no dot on any ribbon`() = onAPhone {
        // Given
        setContent { aPlay(theParty(THE_PARTY_AT_CAMP), width = WidthClass.Phone) }
        val expected = 0

        // When
        val actual = onAllNodes(hasTestTag(RIBBON_MARK), useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a marked ribbon is read out with what waits, so no dot needs seeing`() = onAPhone {
        // Given
        setContent { aPlay(theParty(THE_PARTY_AFRAID_AT_CAMP), width = WidthClass.Phone) }
        val expected = listOf("Corin Vale, $CHIP", "Tobin, $CHIP", "Bram", "Oren")

        // When: the party's ribbons, after the phone's bar's own tabs
        val actual = onAllNodes(tabs).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].single() }.takeLast(4)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val CHIP = "frightened · next fight"
    }
}
