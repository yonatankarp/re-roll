package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import kotlin.test.Test
import kotlin.test.assertEquals

// The mummy in the cellar, a test adventure for a lone hero whose one scene's only way on is a fight with a mummy,
// which outlasts the hero more than three times over, and which has no flight of its own, so running from it leads
// back into the cellar, where a Long Rest brings the mummy back fresh. Played by the bot with the rules' tactics,
// taking every rest a scene offers, the hero runs from the mummy once and fights it out on coming back, so every run
// ends.
class FleeLoopOnDndTest {
    @Test
    fun `a lone hero the smart bot plays runs from the cellar's mummy once and every run ends`() {
        // Given
        val out = mutableListOf<String>()
        val expected = listOf("  Failures: 0") to 0

        // When
        val code = botCommandLine(dndAdventures(repository, listOf(DND_PLUGINS, FLEE_ADVENTURES)))
            .run(listOf("6", "mummy-cellar", "--smart", "--rests", "--difficulty=normal"), out::add) { out += "err $it" }
        val actual = out.filter { it.startsWith("  Failures") || it.startsWith("err") } to code

        // Then
        assertEquals(expected, actual)
    }
}

/** The test adventures beside the shipped plugins, the mummy in the cellar among them. */
private const val FLEE_ADVENTURES = "testing/dnd-flee"
