package com.yonatankarp.reroll.yaml.library

import java.nio.file.Files
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FolderRulingsSourceTest {
    @Test
    fun `a book or file that cannot be read is no section`() = now {
        val folder = Files.createTempDirectory("book")
        folder.resolve("a.md").writeText("# A")
        folder.resolve("rulings.json").writeText("{ not json")
        val source = FolderRulingsSource { mapOf("sage" to folder) }
        assertEquals("# A", source.section("sage", "a.md"))
        assertNull(source.section("sage", "gone.md"))
        assertNull(source.section("sage", "bad\u0000name"))
        assertNull(source.section("errata", "a.md"))
        assertEquals(listOf(emptyMap()), source.rulingMaps())
    }

    @Test
    fun `a file an earlier save had is read where the book's record of section ids leads`() = now {
        val folder = Files.createTempDirectory("book").resolve("sage").also { Files.createDirectory(it) }
        folder.resolve("0002-moss.md").writeText("# Moss")
        folder.resolve(SectionIds.FILE).writeText(
            """{"ids": ["0002-moss"], "aliases": {"0001-moss": "0002-moss", "0001-out": "../outside", "0001-bad": "bad\u0000name"}}""",
        )
        folder.resolveSibling("outside.md").writeText("# Outside")
        val source = FolderRulingsSource { mapOf("sage" to folder) }
        assertEquals("# Moss", source.section("sage", "0001-moss.md"))
        assertNull(source.section("sage", "0001-out.md"))
        assertNull(source.section("sage", "0001-bad.md"))
        assertNull(source.section("sage", "0009-gone.md"))
    }
}

// Runs a block that never waits to its end.
private fun now(block: suspend () -> Unit) {
    var ended: Result<Unit>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { ended = it })
    checkNotNull(ended).getOrThrow()
}
