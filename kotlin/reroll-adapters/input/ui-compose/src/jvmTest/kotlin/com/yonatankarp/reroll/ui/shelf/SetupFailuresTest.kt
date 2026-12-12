package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.ui.fixtures.BrokenSettings
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The setup of the old road where asking what its rule system offers throws, as on a disk that cannot be read, and
// once the disk is mended and the player tries again.
class SetupFailuresTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    @Test
    fun `settings that cannot be read leave the setup failed with what went wrong`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), BrokenSettings(DISK_UNREADABLE), thePictures(), table, worker)
        val expected = SetupScreen.Offer.Failed(Notice(CANNOT_BE_PLAYED, listOf(DISK_UNREADABLE)))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again once the disk is mended offers the settings`() {
        // Given
        val settings = BrokenSettings(DISK_UNREADABLE)
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), settings, thePictures(), table, worker)
        table.advanceUntilIdle()
        settings.mended = true
        val expected = SetupScreen.Offer.Settings(listOf(PACE), mapOf(PACE.id to PACE.default))

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again shows the adventure opening until it is opened`() {
        // Given
        val settings = BrokenSettings(DISK_UNREADABLE)
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), settings, thePictures(), table, worker)
        table.advanceUntilIdle()
        val expected = SetupScreen.Offer.Opening

        // When
        holder.retry()
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again twice before the adventure is opened opens it once`() {
        // Given
        val settings = BrokenSettings(DISK_UNREADABLE)
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), settings, thePictures(), table, worker)
        table.advanceUntilIdle()
        settings.mended = true
        val expected = 2

        // When
        holder.retry()
        holder.retry()
        table.advanceUntilIdle()
        val actual = settings.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a try again that fails again is told as a failure of its own`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), BrokenSettings(DISK_UNREADABLE), thePictures(), table, worker)
        table.advanceUntilIdle()
        val expected = SetupScreen.Offer.Failed(Notice(CANNOT_BE_PLAYED, listOf(DISK_UNREADABLE)), attempt = 1)

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }
}
