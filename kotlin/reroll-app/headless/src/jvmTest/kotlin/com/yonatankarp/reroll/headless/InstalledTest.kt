package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.installed.installed
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Folders
import kotlin.test.Test
import kotlin.test.assertEquals

// A rule system whose rules are put together from the content a run read may find that the content cannot play: the
// adventure is then refused for what it found, and never set out on a table.
class InstalledTest {
    private val goblinAmbush = PluginId.of("goblin-ambush")

    @Test
    fun `an adventure whose content the system cannot play is refused for what it found`() {
        // Given
        val found = listOf(Issue("goblin-ambush", null, "the goblins carry nothing the rules play"), Issue("d6-core", null, "no luck to spend"))
        val packs = installed(Folders(repository), listOf(D6_PACKS), RefusingD6(found))
        val expected = found.toList()

        // When
        val actual = when (val opened = packs.open(goblinAmbush)) {
            is Opened.Refused -> opened.issues
            is Opened.Ready -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }
}
