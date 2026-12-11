package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.preferences.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals

// The desktop's preferences held as the player changes them, written once they settle, and last as the game is left.
@Timeout(10)
class PreferencesKeeperTest {
    private val starting = Preferences(TextSize.Larger, SoundSettings(), Preferences.Window(1024, 700))
    private val louder = Preferences(TextSize.Larger, SoundSettings(volume = 0.9f))
    private val quieter = Preferences(TextSize.Huge, SoundSettings(volume = 0.2f))

    @Test
    fun `changes are written once they have stayed the same for a moment, only the last of them, the window kept`() = runTest {
        // Given
        val file = WrittenPreferences()
        val keeper = PreferencesKeeper(starting, file::write, this)
        val expected = listOf(quieter.copy(window = starting.window))

        // When
        keeper.chosen(louder)
        advanceTimeBy(SETTLED / 2)
        keeper.chosen(quieter)
        advanceUntilIdle()
        val actual = file.written.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the window's size is kept within the least a window may be, beside the preferences chosen`() = runTest {
        // Given
        val file = WrittenPreferences()
        val keeper = PreferencesKeeper(starting, file::write, this)
        val expected = listOf(louder.copy(window = Preferences.Window(Preferences.Window.NARROWEST, 900)))

        // When
        keeper.resized(200, 900)
        keeper.chosen(louder)
        advanceUntilIdle()
        val actual = file.written.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `quitting writes the preferences held before the game is left, and nothing is written after`() = runTest {
        // Given
        val file = WrittenPreferences()
        val keeper = PreferencesKeeper(starting, file::write, this)
        val held = listOf(louder.copy(window = starting.window))
        val expected = held to held

        // When
        keeper.chosen(louder)
        var writtenAsLeft = emptyList<Preferences>()
        keeper.quit { writtenAsLeft = file.written.toList() }
        advanceUntilIdle()
        val actual = writtenAsLeft to file.written.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a write under way as the game is left finishes first, and the write made as it is left lands last`() {
        // Given
        val file = WrittenPreferences(holdingTheFirst = true)
        val keeper = PreferencesKeeper(starting, file::write, CoroutineScope(Dispatchers.IO))
        val expected = true to listOf(louder.copy(window = starting.window), quieter.copy(window = starting.window))

        // When
        keeper.chosen(louder)
        val begun = file.firstBegun.await(WAITED_AT_MOST, TimeUnit.SECONDS)
        keeper.chosen(quieter)
        val leaving = thread { keeper.quit {} }
        // Long enough for a quit that did not wait to have written already.
        Thread.sleep(QUIT_UNDER_WAY)
        file.letGo()
        leaving.join()
        val actual = begun to file.written.toList()

        // Then
        assertEquals(expected, actual)
    }
}

private const val WAITED_AT_MOST = 5L
private const val QUIT_UNDER_WAY = 200L
