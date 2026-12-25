package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsChangingGear
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_ROLLS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_AFRAID_AT_CAMP
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_AT_CAMP
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_CASTING_AT_CAMP
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_IN_A_FIGHT
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.pressOnTheBar
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.table.PAINTING
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.table.SHARP_PAINTING
import kotlin.test.Test

/**
 * The party's sheets and the journal's rolls as pictures, at a desktop's 1280 by 800 and a phone's 400 by 860, drawn
 * from what the old game showed in the goblin ambush: Corin Vale's sheet in the first fight; the party changing gear,
 * reached through the game's own routes with the hero's figures in the top bar, the shortbow's Stow offered and the
 * potion's Drink not, with its hint; Tobin's sheet at the goblins' camp; Corin's at the camp with a fear waiting for the next fight on him and Tobin; Corin's Mage Armor answering Cast between choices; and the rolls from the start to the merchant.
 * Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class SheetPicturesTest {
    private fun theParty(party: List<Sheet>, sheet: ActorId? = null) =
        theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = party)), open = PlayScreen.Open.Party).copy(sheet = sheet)

    private val theRolls = theOldRoadOn(Page.of(aWalkIntoTheFight().copy(rolls = THE_AMBUSH_ROLLS)), open = PlayScreen.Open.Journal)
        .copy(tab = PlayScreen.JournalTab.Rolls, leadsSeen = 2)

    @Test
    fun `a sheet in a fight on a desktop`() = inADesktopWindow {
        // Given
        val expected = "sheet-fight-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a sheet in a fight on a phone`() = onAPhone {
        // Given
        val expected = "sheet-fight-phone"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_IN_A_FIGHT), width = WidthClass.Phone) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `changing gear on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsChangingGear() }) }
        ontoTheRoad()
        val expected = "sheet-gear-desktop"

        // When
        pressOnTheBar(PARTY)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `changing gear on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsChangingGear() }) }
        ontoTheRoad()
        val expected = "sheet-gear-phone"

        // When
        pressOnTheBar(PARTY)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `casting between choices from a sheet on a desktop`() = inADesktopWindow {
        // Given
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_CASTING_AT_CAMP)) } }
        val expected = "sheet-cast-desktop"

        // When
        onNodeWithText("Burning Hands", substring = true, useUnmergedTree = true).performScrollTo()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `casting between choices from a sheet on a phone`() = onAPhone {
        // Given
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_CASTING_AT_CAMP), width = WidthClass.Phone) } }
        val expected = "sheet-cast-phone"

        // When
        onNodeWithText("Burning Hands", substring = true, useUnmergedTree = true).performScrollTo()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a friend's sheet at camp on a desktop`() = inADesktopWindow {
        // Given
        val expected = "sheet-camp-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_AT_CAMP, ActorId("companion-1"))) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a friend's sheet at camp on a phone`() = onAPhone {
        // Given
        val expected = "sheet-camp-phone"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_AT_CAMP, ActorId("companion-1")), width = WidthClass.Phone) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fear waiting for the next fight on a desktop`() = inADesktopWindow {
        // Given
        val expected = "sheet-next-fight-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_AFRAID_AT_CAMP)) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fear waiting for the next fight on a phone`() = onAPhone {
        // Given
        val expected = "sheet-next-fight-phone"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theParty(THE_PARTY_AFRAID_AT_CAMP), width = WidthClass.Phone) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's rolls on a desktop`() = inADesktopWindow {
        // Given
        val expected = "journal-rolls-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theRolls) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's rolls on a phone`() = onAPhone {
        // Given
        val expected = "journal-rolls-phone"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theRolls, width = WidthClass.Phone) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    /** Begins a run on the old road from the shelf, and waits for the road and its painting. */
    private fun ComposeUiTest.ontoTheRoad() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) {
            onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() &&
                listOf(PAINTING, SHARP_PAINTING).any { onAllNodesWithTag(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        }
    }
}
