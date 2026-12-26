package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Bookcase
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.library.readAloudBoxes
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

// A section's read-aloud part is only the blockquotes its library marks to be read to the players: a DM's notes, and a
// sidebar quoted the same way, are never part of it.
class ReadAloudTest {
    // A keep whose gate has a marked box, a sidebar quoted with no mark, and notes; and a hall with notes alone.
    private val library = Bookcase(
        sections = mapOf(
            "adv/0002-keep.md#gate" to "### Gate\n\n> [!read-aloud]\n> A door of oak.\n> It creaks.\n\nThe DM knows it is trapped.\n\n" +
                "> **Sidebar: Doors**\n> Doors stick.\n\n> [!read-aloud]\n> Beyond, a hall.",
            "adv/0002-keep.md#hall" to "### Hall\n\nThe DM knows it is empty.\n\n> A sidebar, unmarked.",
        ),
    )

    @Test
    fun `a section's marked boxes are read aloud without their mark, in the order printed, and its unmarked quote never`() = now {
        // Given
        val expected = listOf("A door of oak.\nIt creaks.", "Beyond, a hall.")

        // When
        val actual = ReadSectionService(library).readAloud("adv", "0002-keep.md", "gate")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section that marks no box, or cannot be read, has nothing to read aloud`() = now {
        // Given
        val expected = listOf(emptyList<String>(), emptyList())

        // When
        val service = ReadSectionService(library)
        val actual = listOf(service.readAloud("adv", "0002-keep.md", "hall"), service.readAloud("adv", "0002-keep.md", "cellar"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a quote that opens unmarked is never read aloud, even where a mark follows inside it`() = now {
        // Given
        val sidebar = Bookcase(sections = mapOf("adv/0003-yard.md" to "## Yard\n\n> A sidebar, unmarked.\n> [!read-aloud]\n> Still the sidebar."))
        val expected = emptyList<String>()

        // When
        val actual = ReadSectionService(sidebar).readAloud("adv", "0003-yard.md")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section at an anchor is read whole for the DM, notes and all`() = now {
        // Given
        val expected = SectionText.Readable("### Hall\n\nThe DM knows it is empty.\n\n> A sidebar, unmarked.")

        // When
        val actual = ReadSectionService(library).read("adv", "0002-keep.md", "hall")

        // Then
        assertEquals(expected, actual)
    }
}

// The one count of read-aloud boxes, which a link's box number and the boxes read aloud share.
class ReadAloudBoxesTest {
    @Test
    fun `each quote opening with the mark is a box, its lines as written with their ends trimmed, and no other quote`() {
        // Given
        val markdown = "## Gate\n\n> [!read-aloud]   \n> A door.  \n> It creaks.\nNotes.\n> [!read-aloud]\n> A hall.\n\n" +
            "> A sidebar.\n> [!read-aloud]\n> Still the sidebar.\n\n>[!read-aloud]\n> Unspaced, no box.\n\n> [!read-aloud]\n"
        val expected = listOf(
            listOf("> [!read-aloud]", "> A door.", "> It creaks."),
            listOf("> [!read-aloud]", "> A hall."),
            listOf("> [!read-aloud]"),
        )

        // When
        val actual = readAloudBoxes(markdown)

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
