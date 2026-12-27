package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.PackageInstalled
import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.ui.fixtures.LANTERN_ROAD
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_RULES
import com.yonatankarp.reroll.ui.fixtures.Storeroom
import com.yonatankarp.reroll.ui.fixtures.TALES
import com.yonatankarp.reroll.ui.fixtures.mapsListed
import com.yonatankarp.reroll.ui.fixtures.talesListed
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.SOMETHING_WRONG
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The Store's holder installing the tales' packages: The Lantern Road, to install, and the Old Road Rules, to update.
class StoreInstallHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun theStore(room: Storeroom = Storeroom(talesListed, mapsListed)) = StoreHolder(room.cases, table, worker).also { it.listed() }

    private fun StoreHolder.listed(): StoreScreen.Listed {
        table.advanceUntilIdle()
        return now()
    }

    private fun StoreHolder.now(): StoreScreen.Listed = when (val screen = screen.value) {
        StoreScreen.Listing, is StoreScreen.Failed -> error("The stores are not listed")
        is StoreScreen.Listed -> screen
    }

    private fun StoreScreen.Listed.statusOf(title: String): PackageStatus? =
        stores.firstNotNullOfOrNull { store -> (store.offer as? StoreOffer.Read)?.packages?.firstOrNull { it.title == title } }?.status

    @Test
    fun `a package being installed is marked so and nothing else is taken meanwhile`() {
        // Given
        val holder = theStore()
        val expected = LANTERN_ROAD to true

        // When
        holder.install(TALES, LANTERN_ROAD)
        val installing = holder.now()
        val actual = installing.installing to installing.busy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package installed is told and listed again as installed`() {
        // Given
        val holder = theStore()
        val expected = "The Lantern Road installed." to PackageStatus.Installed

        // When
        holder.install(TALES, LANTERN_ROAD)
        val listed = holder.listed()
        val actual = listed.told to listed.statusOf("The Lantern Road")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package installed with what it needs tells each in the order they went in`() {
        // Given
        val installs = mapOf(LANTERN_ROAD to PackageInstalled.Installed(listOf("Old Road Rules", "The Lantern Road")))
        val holder = theStore(Storeroom(talesListed, installs = installs))
        val expected = "Old Road Rules, The Lantern Road installed."

        // When
        holder.install(TALES, LANTERN_ROAD)
        val actual = holder.listed().told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an install that stops before anything went in is told why`() {
        // Given
        val said = "The Lantern Road needs old-road-rules, which none of your stores has."
        val holder = theStore(Storeroom(talesListed, installs = mapOf(LANTERN_ROAD to PackageInstalled.Refused(emptyList(), said))))
        val expected = said to null

        // When
        holder.install(TALES, LANTERN_ROAD)
        val listed = holder.listed()
        val actual = listed.told to listed.installing

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an install that stops partway tells why and what went in before it`() {
        // Given
        val refused = PackageInstalled.Refused(listOf("Old Road Rules"), "The Lantern Road didn't download.")
        val holder = theStore(Storeroom(talesListed, installs = mapOf(LANTERN_ROAD to refused)))
        val expected = "The Lantern Road didn't download. Old Road Rules installed before it stopped."

        // When
        holder.install(TALES, LANTERN_ROAD)
        val actual = holder.listed().told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an install that throws is told as gone wrong and nothing is left installing`() {
        // Given
        val room = Storeroom(talesListed)
        val holder = theStore(room)
        room.refusing = true
        val expected = Notice(SOMETHING_WRONG, listOf("The keychain refused")) to null

        // When
        holder.install(TALES, OLD_ROAD_RULES)
        val listed = holder.listed()
        val actual = listed.failure to listed.installing

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second install while one goes in is not taken`() {
        // Given
        val holder = theStore()
        val expected = LANTERN_ROAD

        // When
        holder.install(TALES, LANTERN_ROAD)
        holder.install(TALES, OLD_ROAD_RULES)
        val actual = holder.now().installing

        // Then
        assertEquals(expected, actual)
    }
}
