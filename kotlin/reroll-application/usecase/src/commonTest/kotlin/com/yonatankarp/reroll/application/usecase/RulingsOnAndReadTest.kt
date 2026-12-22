package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.output.RulingsSource
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals

class RulingsOnAndReadTest {
    private val loud = RulingRef("sage", "answers.md", "Is Hush loud?")
    private val errata = RulingRef("errata", "gone.md", "Hush")
    private val read = mutableListOf<String>()

    private fun rulings(vararg books: RulingRef) = RulingsService(
        object : RulingsSource {
            override fun rulingMaps() = books.map { mapOf("phb/spells.md" to listOf(it)) }

            override suspend fun section(book: String, file: String): String? {
                read += file
                return "## Is Hush loud?\n\nNo.\n\n## Is Gloom dark?\n\nYes.".takeIf { book == "sage" }
            }
        },
    )

    @Test
    fun `every book's rulings on a section are listed without reading any`() {
        assertEquals(listOf(loud, errata), rulings(loud, errata).on("phb", "spells.md"))
        assertEquals(emptyList(), rulings(loud).on("phb", "feats.md"))
        assertEquals(emptyList(), read)
    }

    @Test
    fun `a ruling is its own part, or unreadable without its book`() = now {
        assertEquals(RulingText.Readable("## Is Hush loud?\n\nNo."), rulings(loud).read(loud))
        assertEquals(RulingText.Unreadable, rulings(errata).read(errata))
    }
}

// Runs a block that never waits to its end.
private fun now(block: suspend () -> Unit) {
    var ended: Result<Unit>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { ended = it })
    checkNotNull(ended).getOrThrow()
}
