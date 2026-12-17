package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.fixtures.AMBIENCE
import com.yonatankarp.reroll.ui.fixtures.EFFECTS
import com.yonatankarp.reroll.ui.fixtures.MUSIC
import com.yonatankarp.reroll.ui.fixtures.NARRATION
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.VOLUME
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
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
        openTheMenu()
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
        openTheMenu()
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
        openTheMenu()
        settled()
        val expected = listOf(reading.copy(sound = reading.sound.copy(volume = QUIET / WHOLE)))

        // When
        onNodeWithContentDescription(VOLUME).performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(QUIET) }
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
        openTheMenu()
        settled()
        val expected = QUIET

        // When
        onNodeWithContentDescription(VOLUME).performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(QUIET) }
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
        largerBy(1)
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrow key moves the volume five at a time`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading, onPreferences = { sent += it }) }
        settled()
        openTheMenu()
        settled()
        onNodeWithContentDescription(VOLUME).requestFocus()
        val expected = listOf(reading.copy(sound = reading.sound.copy(volume = LOUDER / WHOLE)))

        // When
        onNodeWithContentDescription(VOLUME).performKeyInput { pressKey(Key.DirectionRight) }
        settled()
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each sound is read out as a switch`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading) }
        settled()
        openTheMenu()
        settled()
        val sounds = listOf(AMBIENCE, MUSIC, EFFECTS, NARRATION)
        val expected = sounds.associateWith { Role.Switch }

        // When
        val actual = sounds.associateWith { onNodeWithText(it).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrow key on the text size takes it a step`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading, onPreferences = { sent += it }) }
        settled()
        openTheMenu()
        settled()
        onNodeWithContentDescription(TEXT_SIZE).requestFocus()
        val expected = listOf(reading.copy(textSize = TextSize.Large))

        // When
        onNodeWithContentDescription(TEXT_SIZE).performKeyInput { pressKey(Key.DirectionRight) }
        settled()
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the text size prints its step and share`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading.copy(textSize = TextSize.Larger)) }
        settled()
        val expected = 1

        // When
        openTheMenu()
        settled()
        val actual = onAllNodesWithText("Larger, 130%").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at its loudest an arrow sends the volume no louder`() = inADesktopWindow {
        // Given
        val loudest = reading.copy(sound = reading.sound.copy(volume = 1f))
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = loudest, onPreferences = { sent += it }) }
        settled()
        openTheMenu()
        settled()
        onNodeWithContentDescription(VOLUME).requestFocus()
        val expected = emptyList<Float>()

        // When
        onNodeWithContentDescription(VOLUME).performKeyInput { pressKey(Key.DirectionRight) }
        settled()
        val actual = sent.map { it.sound.volume }.filter { it > 1f }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the largest text an arrow sends nothing larger`() = inADesktopWindow {
        // Given
        val largest = TextSize.Largest
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading.copy(textSize = largest), onPreferences = { sent += it }) }
        settled()
        openTheMenu()
        settled()
        onNodeWithContentDescription(TEXT_SIZE).requestFocus()
        val expected = emptyList<Preferences>()

        // When
        onNodeWithContentDescription(TEXT_SIZE).performKeyInput { pressKey(Key.DirectionRight) }
        settled()
        val actual = sent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the text size is read out by its step and share in words`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), preferences = reading.copy(textSize = TextSize.Larger)) }
        settled()
        val expected = "Larger, 130 percent"

        // When
        openTheMenu()
        settled()
        val actual = onNodeWithContentDescription(TEXT_SIZE).fetchSemanticsNode().config[SemanticsProperties.StateDescription]

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val QUIET = 30f
        const val LOUDER = 75f
        const val WHOLE = 100f
    }
}
