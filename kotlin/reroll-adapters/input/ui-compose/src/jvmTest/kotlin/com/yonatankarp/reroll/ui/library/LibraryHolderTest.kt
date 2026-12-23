package com.yonatankarp.reroll.ui.library

import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.ui.fixtures.CRAWLING
import com.yonatankarp.reroll.ui.fixtures.DROPPING_PRONE
import com.yonatankarp.reroll.ui.fixtures.GRAPPLED
import com.yonatankarp.reroll.ui.fixtures.HOMEBREW
import com.yonatankarp.reroll.ui.fixtures.ON_PRONE
import com.yonatankarp.reroll.ui.fixtures.PRONE
import com.yonatankarp.reroll.ui.fixtures.SRD
import com.yonatankarp.reroll.ui.fixtures.SRD_SECTIONS
import com.yonatankarp.reroll.ui.fixtures.SRD_TITLE
import com.yonatankarp.reroll.ui.fixtures.Sages
import com.yonatankarp.reroll.ui.fixtures.Stacks
import com.yonatankarp.reroll.ui.fixtures.aHomebrewBook
import com.yonatankarp.reroll.ui.fixtures.aTornBook
import com.yonatankarp.reroll.ui.fixtures.theLibrary
import com.yonatankarp.reroll.ui.fixtures.theSrd
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun theLibraryOf(stacks: Stacks = Stacks(), sages: Sages = Sages()) = LibraryHolder(theLibrary(stacks, sages), table, worker)

    private fun LibraryHolder.settled(): LibraryScreen {
        table.advanceUntilIdle()
        return screen.value
    }

    private fun LibraryHolder.listed(): LibraryScreen.Listed = when (val screen = settled()) {
        LibraryScreen.Listing, is LibraryScreen.Failed -> error("The books are not listed")
        is LibraryScreen.Listed -> screen
    }

    @Test
    fun `the books are being listed until the library has listed them`() {
        // Given
        val expected = LibraryScreen.Listing

        // When
        val actual = theLibraryOf().screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the books are listed with the first open and those that cannot be opened apart`() {
        // Given
        val torn = aTornBook()
        val stacks = Stacks(listOf(ShelvedBook.Opened(theSrd()), torn, ShelvedBook.Opened(aHomebrewBook())))
        val expected = LibraryScreen.Listed(listOf(theSrd(), aHomebrewBook()), listOf(torn), open = SRD)

        // When
        val actual = theLibraryOf(stacks).listed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a library that cannot be listed has failed with what went wrong`() {
        // Given
        val expected = LibraryScreen.Failed(Notice(CANT_LIST, listOf("The shelf gave way")))

        // When
        val actual = theLibraryOf(Stacks(failing = 1)).settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again lists the books afresh`() {
        // Given
        val holder = theLibraryOf(Stacks(failing = 1))
        holder.settled()
        val expected = listOf(SRD, HOMEBREW)

        // When
        holder.retry()
        val actual = holder.listed().books.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a try again that fails again is told as a new failure`() {
        // Given
        val holder = theLibraryOf(Stacks(failing = 2))
        holder.settled()
        val expected = 1

        // When
        holder.retry()
        val actual = (holder.settled() as? LibraryScreen.Failed)?.attempt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again while the books are listed lists nothing more`() {
        // Given
        val stacks = Stacks()
        val holder = theLibraryOf(stacks)
        holder.settled()
        val expected = 1

        // When
        holder.retry()
        holder.settled()
        val actual = stacks.listings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening another book lists its headings with the search begun afresh`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        holder.search("prone")
        val expected = HOMEBREW to ""

        // When
        holder.openBook(HOMEBREW)
        val actual = holder.listed().let { it.open to it.query }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening the open book closes it`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        val expected: String? = null

        // When
        holder.openBook(SRD)
        val actual = holder.listed().open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a search finds the open book's headings holding it whatever their letter case`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        val expected = listOf(DROPPING_PRONE, PRONE)

        // When
        holder.search(" PRONE ")
        val actual = holder.listed().found

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a search for nothing finds every heading of the open book`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        holder.search("grap")
        val expected = theSrd().sections

        // When
        holder.search("")
        val actual = holder.listed().found

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section is read with the rulings other books make on it`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        val expected = LibraryScreen.Reading(SRD, SRD_TITLE, PRONE, listOf(ON_PRONE), SectionText.Readable(SRD_SECTIONS.getValue("$SRD/${PRONE.file}")))

        // When
        holder.read(PRONE)
        val actual = holder.listed().reading

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section is shown chosen before its text is read`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        val expected = LibraryScreen.Reading(SRD, SRD_TITLE, GRAPPLED)

        // When
        holder.read(GRAPPLED)
        val actual = (holder.screen.value as? LibraryScreen.Listed)?.reading

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section whose reading throws is told as unreadable`() {
        // Given
        val holder = theLibraryOf(Stacks(torn = setOf("$SRD/${PRONE.file}")))
        holder.settled()
        val expected = SectionText.Unreadable

        // When
        holder.read(PRONE)
        val actual = holder.listed().reading?.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section read after another shows the last chosen`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        val expected = GRAPPLED

        // When
        holder.read(PRONE)
        holder.read(GRAPPLED)
        val actual = holder.listed().reading?.section

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section read before another that comes to an end after it leaves the last chosen shown`() {
        // Given
        val gate = CompletableDeferred<Unit>()
        val holder = theLibraryOf(Stacks(held = mapOf("$SRD/${GRAPPLED.file}" to gate)))
        holder.settled()
        val expected = SectionText.Readable(SRD_SECTIONS.getValue("$SRD/${PRONE.file}"))

        // When
        holder.read(GRAPPLED)
        holder.read(PRONE)
        holder.settled()
        gate.complete(Unit)
        val actual = holder.listed().reading?.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting a section away goes back to the headings`() {
        // Given
        val holder = theLibraryOf()
        holder.settled()
        holder.read(PRONE)
        holder.settled()
        val expected: LibraryScreen.Reading? = null

        // When
        holder.closeSection()
        val actual = holder.listed().reading

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section is read from the book open when it is chosen`() {
        // Given
        val stacks = Stacks()
        val holder = theLibraryOf(stacks)
        holder.settled()
        holder.openBook(HOMEBREW)
        val expected = listOf("$HOMEBREW/${CRAWLING.file}")

        // When
        holder.read(CRAWLING)
        holder.settled()
        val actual = stacks.read

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ruling whose reading throws is told as unreadable`() {
        // Given
        val holder = LibraryHolder(theLibrary(sages = Sages(torn = setOf(ON_PRONE))), table, EmptyCoroutineContext)
        val expected = RulingText.Unreadable

        // When
        val actual = runBlocking { holder.ruling(ON_PRONE) }

        // Then
        assertEquals(expected, actual)
    }
}
