package com.yonatankarp.reroll.ui

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.RE_ROLL_1_2
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.saves.SaveEntry
import com.yonatankarp.reroll.ui.saves.Saves
import com.yonatankarp.reroll.ui.saves.SavesScreen
import com.yonatankarp.reroll.ui.shelf.Setup
import com.yonatankarp.reroll.ui.shelf.SetupScreen
import com.yonatankarp.reroll.ui.shelf.Shelf
import com.yonatankarp.reroll.ui.shelf.ShelfScreen
import com.yonatankarp.reroll.ui.update.UpdateOffer
import com.yonatankarp.reroll.ui.update.UpdateScreen
import kotlin.test.Test
import kotlin.test.assertEquals

// What a screen reader is told on the setup, the saved games, the shelf and the update: the keys at a page's foot as
// one sentence, the setup's way back, and the update being fetched as it is told.
@OptIn(ExperimentalTestApi::class)
class R2ReadAloudTest {
    private fun ComposeUiTest.readOut(said: String): Int = onAllNodes(hasContentDescription(said)).fetchSemanticsNodes().size

    private fun ComposeUiTest.aSetup() = setContent {
        BookTheme {
            Setup(
                SetupScreen(cardOf(THE_OLD_ROAD), offer = SetupScreen.Offer.Settings(listOf(PACE), mapOf(PACE.id to Option.Id("steady")))),
                WidthClass.Desktop, { _, _ -> }, {}, {},
            )
        }
    }

    @Test
    fun `the setup's keys are read out as one sentence`() = inADesktopWindow {
        // Given
        aSetup()
        val expected = 1

        // When
        val actual = readOut("Arrow keys move between the options; Return chooses; each option's number key chooses it directly")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the setup's back is read out as back to the adventures`() = inADesktopWindow {
        // Given
        aSetup()
        val expected = 1

        // When
        val actual = readOut("Back to the adventures")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the saved games' keys are read out as one sentence`() = inADesktopWindow {
        // Given
        val kept = SaveEntry.Loadable(
            SaveName(PluginId.of(THE_OLD_ROAD), "kept"), cardOf(THE_OLD_ROAD), titleOf(THE_OLD_ROAD), null, null, "Saved · 1 hr. ago", null, null,
        )
        setContent { BookTheme { Saves(SavesScreen.Listed(listOf(kept), selected = kept.name), WidthClass.Desktop, {}, {}, {}, {}, {}, {}) } }
        val expected = 1

        // When
        val actual = readOut("Arrow keys move between saves; Return loads the chosen one; each save's number key chooses it directly")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shelf's keys are read out as one sentence`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(ShelfScreen.Listed(listOf(cardOf(THE_OLD_ROAD))), WidthClass.Desktop, {}, {}, {}, {}) } }
        val expected = 1

        // When
        val actual = readOut("Arrow keys move between adventures; Return chooses; each adventure's number key chooses it directly")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the update being fetched is told when the reader is free`() = inADesktopWindow {
        // Given
        setContent { BookTheme { UpdateOffer(UpdateScreen.Installing(RE_ROLL_1_2), {}, {}, {}) } }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText("Getting Re-roll 1.2.0…").fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }
}
