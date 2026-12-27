package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

// The table an adventure is set out at is handed all the content of its run, so a rule system can build what it plays
// from it, and may refuse the adventure for what it finds wrong there. The tale requires the book zed, of a foe and a
// trick; the tale's own foe replaces zed's.
class TableContentTest {
    private fun aTaleOfZed() = aTale {
        manifest("main/rules/zed")
        file("main/rules/zed/tricks/a.yaml", "- { id: zed:trick/t }\n")
        file("main/rules/zed/foes/a.yaml", "- { id: zed:foe/x, menace: 2 }\n")
        manifest("main/adventures/tale", requires = listOf("zed" to "^1"))
        file("main/adventures/tale/foes/a.yaml", "- { id: tale:foe/x, replaces: zed:foe/x }\n")
    }

    @Test
    fun `the table is handed the entries that play by precedence and each piece not played yet`() {
        // Given
        val tables = Tables()
        val source = aTaleOfZed().source("main", tables = tables)
        val expected = listOf(
            listOf("tale:foe/x", "zed:trick/t") to
                listOf(Content.NotPlayed(PluginId.of("zed"), "main/rules/zed/foes/a.yaml", "0.menace", "menace")),
        )

        // When
        source.open(PluginId.of("tale"))
        val actual = tables.contents.map { content -> content.entries.map { "${it.id}" } to content.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure the table refuses is refused with what it was told`() {
        // Given
        val refusal = Opened.Refused(listOf(Issue("tale", null, "the rulebook has no pregen")))
        val source = aTaleOfZed().source("main", tables = Tables(refusal))
        val expected = refusal.issues

        // When
        val actual = source.issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure the table refuses is read again and handed again each time it is opened`() {
        // Given
        val tables = Tables(Opened.Refused(listOf(Issue("tale", null, "the rulebook has no pregen"))))
        val source = aTaleOfZed().source("main", tables = tables)
        val expected = 2

        // When
        repeat(2) { source.open(PluginId.of("tale")) }
        val actual = tables.contents.size

        // Then
        assertEquals(expected, actual)
    }
}
