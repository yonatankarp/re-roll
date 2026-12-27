package com.yonatankarp.reroll.ui.print

import com.yonatankarp.reroll.ui.fixtures.Filler
import com.yonatankarp.reroll.ui.fixtures.FormShelf
import com.yonatankarp.reroll.ui.fixtures.HeldWorker
import com.yonatankarp.reroll.ui.fixtures.Pressroom
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_AT_CAMP
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// A sheet of the party put on paper from the party's drawer, and the official sheet looked for and filled.
class PaperHolderTest {
    private companion object {
        const val THE_CAMP = "Camp in the Pines"
    }

    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val corin = THE_PARTY_AT_CAMP.first()

    private fun aHolder(
        print: Pressroom = Pressroom(),
        find: FormShelf = FormShelf(true),
        fill: Filler = Filler(),
        on: CoroutineContext = worker,
    ) = PaperHolder(PrintCases(print, find, fill, PaperWay.PrintOrSave), THE_AMBUSH, table, on)

    @Test
    fun `the official sheet is not offered before it is looked for`() {
        // When
        val actual = aHolder().paper.value.official

        // Then
        assertFalse(actual)
    }

    @Test
    fun `the official sheet is offered once it is found in the content folder`() {
        // Given
        val holder = aHolder(find = FormShelf(true))

        // When
        holder.look()
        table.advanceUntilIdle()
        val actual = holder.paper.value.official

        // Then
        assertTrue(actual)
    }

    @Test
    fun `the official sheet taken out of the content folder is no longer offered when the drawer opens again`() {
        // Given
        val holder = aHolder(find = FormShelf(true, false))
        holder.look()
        table.advanceUntilIdle()

        // When
        holder.look()
        table.advanceUntilIdle()
        val actual = holder.paper.value.official

        // Then
        assertFalse(actual)
    }

    @Test
    fun `an official sheet that cannot be looked for is not offered, and nothing is told`() {
        // Given
        val holder = aHolder(find = FormShelf(fails = "the folder can't be read"))
        val expected = Paper()

        // When
        holder.look()
        table.advanceUntilIdle()
        val actual = holder.paper.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet printed names the adventure it was printed from`() {
        // Given
        val press = Pressroom()
        val holder = aHolder(print = press)
        val expected = listOf(corin.title to THE_AMBUSH)

        // When
        holder.print(corin, null)
        table.advanceUntilIdle()
        val actual = press.printed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet printed in a scene names the scene after the adventure`() {
        // Given
        val press = Pressroom()
        val holder = aHolder(print = press)
        val expected = listOf(corin.title to "$THE_AMBUSH · $THE_CAMP")

        // When
        holder.print(corin, THE_CAMP)
        table.advanceUntilIdle()
        val actual = press.printed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the official sheet is filled from the sheet shown`() {
        // Given
        val filler = Filler()
        val holder = aHolder(fill = filler)
        val expected = listOf(corin.title)

        // When
        holder.fill(corin)
        table.advanceUntilIdle()
        val actual = filler.filled

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet that could not be printed is told with what went wrong`() {
        // Given
        val holder = aHolder(print = Pressroom(fails = "no viewer opens PDF files"))
        val expected = Notice(CANT_PRINT, listOf("no viewer opens PDF files"))

        // When
        holder.print(corin, null)
        table.advanceUntilIdle()
        val actual = holder.paper.value.notice

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an official sheet that could not be filled is told with what went wrong`() {
        // Given
        val holder = aHolder(fill = Filler(fails = "not a form to fill"))
        val expected = Notice(CANT_FILL, listOf("not a form to fill"))

        // When
        holder.fill(corin)
        table.advanceUntilIdle()
        val actual = holder.paper.value.notice

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what went wrong is put away by the next press that works`() {
        // Given
        val holder = aHolder(print = Pressroom(fails = "no viewer opens PDF files"))
        holder.print(corin, null)
        table.advanceUntilIdle()

        val expected: Notice? = null

        // When
        holder.fill(corin)
        table.advanceUntilIdle()
        val actual = holder.paper.value.notice

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what went wrong is put away as soon as the next press starts`() {
        // Given
        val slow = HeldWorker(free = true)
        val holder = aHolder(print = Pressroom(fails = "no viewer opens PDF files"), on = slow)
        holder.print(corin, null)
        table.advanceUntilIdle()
        slow.hold()
        val expected: Notice? = null

        // When
        holder.fill(corin)
        table.advanceUntilIdle()
        val actual = holder.paper.value.notice

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second press while a sheet is put on paper is not taken`() {
        // Given
        val press = Pressroom()
        val slow = HeldWorker()
        val holder = aHolder(print = press, on = slow)
        val expected = 1

        // When
        holder.print(corin, null)
        table.advanceUntilIdle()
        holder.print(corin, null)
        table.advanceUntilIdle()
        slow.letGo()
        table.advanceUntilIdle()
        val actual = press.printed.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drawer shows a sheet being put on paper until it is`() {
        // Given
        val slow = HeldWorker()
        val holder = aHolder(on = slow)

        // When
        holder.print(corin, null)
        table.advanceUntilIdle()
        val actual = holder.paper.value.working

        // Then
        assertTrue(actual)
    }
}
