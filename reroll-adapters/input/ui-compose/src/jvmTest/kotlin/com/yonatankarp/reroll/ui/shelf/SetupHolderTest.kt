package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.NO_ATTIC
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.THE_BRIDGE
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_TOWER
import com.yonatankarp.reroll.ui.fixtures.THE_WELL
import com.yonatankarp.reroll.ui.fixtures.WatchedSettings
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.noSettingsFor
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals

class SetupHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val steady = Option.Id("steady")
    private val swift = Option.Id("swift")
    private val slow = Option.Id("slow")
    private val none = Option.Id("none")
    private val some = Option.Id("some")

    @Test
    fun `the setup is opening until the settings are offered`() {
        // Given
        val expected = SetupScreen.Offer.Opening

        // When
        val actual = SetupHolder(cardOf(THE_OLD_ROAD), theSettings(PACE), thePictures(), table, worker).screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each setting offered starts at its default`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), theSettings(PACE, OMENS), thePictures(), table, worker)
        val expected = SetupScreen.Offer.Settings(listOf(PACE, OMENS), mapOf(PACE.id to steady, OMENS.id to none))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure whose rule system asks for nothing is offered no settings`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), theSettings(), thePictures(), table, worker)
        val expected = SetupScreen.Offer.Settings(emptyList(), emptyMap())

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be opened is refused with what is wrong in its files in its details`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), noSettingsFor(THE_OLD_ROAD), thePictures(), table, worker)
        val expected = SetupScreen.Offer.Refused(Notice(CANNOT_BE_PLAYED, listOf(NO_ATTIC)))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the settings are asked for the adventure being set up on the worker off the thread that draws`() {
        // Given
        val settings = WatchedSettings()
        val expected = listOf(PluginId.of(THE_LIGHTHOUSE) to WORKER)

        // When
        Executors.newSingleThreadExecutor { Thread(it, WORKER) }.asCoroutineDispatcher().use { worker ->
            runBlocking { SetupHolder(cardOf(THE_LIGHTHOUSE), settings, thePictures(), this, worker) }
        }
        val actual = settings.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing an option of one setting keeps the others choices`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), theSettings(PACE, OMENS), thePictures(), table, worker)
        table.advanceUntilIdle()
        val expected = mapOf(PACE.id to steady, OMENS.id to some)

        // When
        holder.choose(OMENS.id, some)
        val actual = holder.screen.value.chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing again for a setting takes the place of the choice before`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), theSettings(PACE, OMENS), thePictures(), table, worker)
        table.advanceUntilIdle()
        holder.choose(PACE.id, swift)
        val expected = mapOf(PACE.id to slow, OMENS.id to none)

        // When
        holder.choose(PACE.id, slow)
        val actual = holder.screen.value.chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice made while the adventure is opening changes nothing`() {
        // Given
        val holder = SetupHolder(cardOf(THE_OLD_ROAD), theSettings(PACE), thePictures(), table, worker)
        val expected = SetupScreen.Offer.Opening

        // When
        holder.choose(PACE.id, swift)
        val actual = holder.screen.value.offer

        // Then
        assertEquals(expected, actual)
    }

    // The old road's cover is a picture; the tower's bytes are none, the well's are not there, and the lighthouse names
    // no cover.
    @Test
    fun `the cover is shown once read when it is a picture`() {
        // Given
        val adventures = listOf(THE_OLD_ROAD, THE_TOWER, THE_WELL, THE_LIGHTHOUSE)
        val expected = listOf(true, false, false, false)

        // When
        val actual = adventures.map { adventure ->
            val holder = SetupHolder(cardOf(adventure), theSettings(), thePictures(), table, worker)
            table.advanceUntilIdle()
            holder.screen.value.cover != null
        }

        // Then
        assertEquals(expected, actual)
    }

    // Run under the test's own runner, which fails on any failure the holder's work leaves uncaught.
    @Test
    fun `a cover whose reading fails leaves the setup without one`() = table.runTest {
        // Given
        val holder = SetupHolder(cardOf(THE_BRIDGE), theSettings(), thePictures(), this, worker)
        val expected = null

        // When
        advanceUntilIdle()
        val actual = holder.screen.value.cover

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cover is read from where the card says it is`() {
        // Given
        val gallery = Gallery()
        SetupHolder(cardOf(THE_OLD_ROAD), theSettings(), thePictures(gallery), table, worker)
        val expected = listOf(cardOf(THE_OLD_ROAD).cover)

        // When
        table.advanceUntilIdle()
        val actual = gallery.asked.map { (path) -> path }

        // Then
        assertEquals(expected, actual)
    }

    /** The option chosen for each setting, none before the settings are offered. */
    private val SetupScreen.chosen: Map<SystemSetting.Id, Option.Id>
        get() = when (val offer = offer) {
            SetupScreen.Offer.Opening, is SetupScreen.Offer.Refused, is SetupScreen.Offer.Failed -> emptyMap()
            is SetupScreen.Offer.Settings -> offer.chosen
        }

    private companion object {
        const val WORKER = "the setup's worker"
    }
}
