package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals

// The black box as the harness wires it keeps a run under its autosave as it starts, as the game always has, through
// the start use case it is handed: the black box itself calls no autosave.
class BlackBoxAutosavesTest {
    private val ambush = PluginId.of("goblin-ambush")

    @Test
    fun `a run the black box starts is kept under its autosave before it is answered`() {
        // Given
        val saves = Files.createTempDirectory("saves")
        val expected = listOf("case-1-autosave.json")

        // When
        blackBox(theD6Packs(), saves).play(Command.Start(ambush, "case-1", emptyMap()))
        val actual = saves.resolve(ambush.toString()).listDirectoryEntries("*-autosave.json").map { it.name }

        // Then
        assertEquals(expected, actual)
    }
}
