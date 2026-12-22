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
}

// Runs a block that never waits to its end.
private fun now(block: suspend () -> Unit) {
    var ended: Result<Unit>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { ended = it })
    checkNotNull(ended).getOrThrow()
}
