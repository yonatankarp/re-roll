package com.yonatankarp.reroll.ui.frame

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.composable
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.preferences.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals

// The Menu's At the table: the switch of the odds written in words beside the choices, on as the game starts.
@OptIn(ExperimentalTestApi::class)
class OddsInWordsSwitchTest {
    private val sent = mutableListOf<Preferences>()

    @Test
    fun `odds in words turned off at the table is sent up at once`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), onPreferences = { sent += it }) }
        settled()
        openTheMenu()
        settled()
        onNodeWithText(MenuTab.Table.label).performClick()
        settled()
        val expected = listOf(Preferences(oddsInWords = false))

        // When
        onNodeWithText(ODDS_IN_WORDS).performClick()
        settled()
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `odds in words kept off shows its switch off`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = Preferences(oddsInWords = false)) }
        settled()
        openTheMenu()
        settled()
        onNodeWithText(MenuTab.Table.label).performClick()
        settled()

        // When
        val actual = onNodeWithText(ODDS_IN_WORDS)

        // Then
        actual.assertIsOff()
    }

    @Test
    fun `odds in words kept off reaches every screen in the frame`() = inADesktopWindow {
        // Given
        val expected = false
        var seen = true
        setContent {
            BookTheme(false) {
                Frame(Route.Saves, TextSize.Regular, {}, SoundSettings(), {}, oddsInWords = false) {
                    composable<Route.Saves> {
                        seen = LocalOddsInWords.current
                        Text(SHOWN)
                    }
                }
            }
        }

        // When
        settled()
        val actual = seen

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val SHOWN = "Saves"
    }
}
