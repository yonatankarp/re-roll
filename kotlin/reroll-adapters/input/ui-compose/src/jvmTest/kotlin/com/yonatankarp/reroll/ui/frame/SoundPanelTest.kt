package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.MUSIC
import com.yonatankarp.reroll.ui.fixtures.NARRATION
import com.yonatankarp.reroll.ui.fixtures.SOUND
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.VOLUME
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.preferences.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals

// The player's preferences as the game starts: narration on, and the rest as the game has them.
@OptIn(ExperimentalTestApi::class)
class SoundPanelTest {
    private val reading = Preferences(sound = SoundSettings(narration = true))
    private val sent = mutableListOf<Preferences>()

    @Test
    fun `the sound drawer shows what the player hears as it is`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading) }
        settled()

        // When
        onNodeWithText(SOUND).performClick()
        settled()
        val actual = onNodeWithText(NARRATION)

        // Then
        actual.assertIsOn()
    }

    @Test
    fun `a sound turned off in the drawer is sent up at once`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading, onPreferences = { sent += it }) }
        settled()
        onNodeWithText(SOUND).performClick()
        settled()
        val expected = listOf(reading.copy(sound = reading.sound.copy(music = false)))

        // When
        onNodeWithText(MUSIC).performClick()
        settled()
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the volume set in the drawer is sent up at once`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading, onPreferences = { sent += it }) }
        settled()
        onNodeWithText(SOUND).performClick()
        settled()
        val expected = listOf(reading.copy(sound = reading.sound.copy(volume = QUIET / WHOLE)))

        // When
        onNodeWithContentDescription(VOLUME).performSemanticsAction(SemanticsActions.SetProgress) { it(QUIET) }
        settled()
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the volume slider stands where the volume set leaves it`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading) }
        settled()
        onNodeWithText(SOUND).performClick()
        settled()
        val expected = QUIET

        // When
        onNodeWithContentDescription(VOLUME).performSemanticsAction(SemanticsActions.SetProgress) { it(QUIET) }
        settled()
        val actual = onNodeWithContentDescription(VOLUME).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step of the text size is sent up as a preference`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading, onPreferences = { sent += it }) }
        settled()
        val expected = listOf(reading.copy(textSize = TextSize.Large))

        // When
        onNodeWithText(LARGER).performClick()
        settled()
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val QUIET = 30f
        const val WHOLE = 100f
    }
}
