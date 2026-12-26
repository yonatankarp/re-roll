package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Bookcase
import com.yonatankarp.reroll.application.port.input.library.SectionText
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadSectionTest {
    private val library = Bookcase(sections = mapOf("srd52/0001-prone.md" to "### Prone\n\nYou are on the ground."))

    @Test
    fun `a section is read as its book has it`() = now {
        // Given
        val expected = SectionText.Readable("### Prone\n\nYou are on the ground.")

        // When
        val actual = ReadSectionService(library).read("srd52", "0001-prone.md")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section its book does not keep is unreadable`() = now {
        // Given
        val expected = SectionText.Unreadable

        // When
        val actual = ReadSectionService(library).read("srd52", "0002-gone.md")

        // Then
        assertEquals(expected, actual)
    }
}

// Runs a block that never waits to its end.
private fun now(block: suspend () -> Unit) {
    var ended: Result<Unit>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { ended = it })
    checkNotNull(ended).getOrThrow()
}
