package com.yonatankarp.reroll.kernel.content

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ContentIdTest {
    // PluginId.of is for ids written in code: the same rule as parse, but a bad id is an error, not a null.
    @Test
    fun aPluginIdWrittenInCodeMustBeValid() {
        assertEquals(PluginId.parse("phb.2024"), PluginId.of("phb.2024"))
        for (text in listOf("", "Not Valid", "-srd52")) {
            assertFailsWith<IllegalArgumentException>("\"$text\"") { PluginId.of(text) }
        }
    }

    @Test
    fun splitsAnIdIntoPluginKindAndName() {
        val id = assertNotNull(ContentId.parse("phb.2024:monster-family/goblin-warrior-2"))
        assertEquals("phb.2024", id.plugin.value)
        assertEquals("monster-family", id.kind)
        assertEquals("goblin-warrior-2", id.name)
    }

    @Test
    fun printsBackTheTextItWasParsedFrom() {
        for (text in listOf("srd52:spell/fire-bolt", "0a.b-c:x/9")) {
            assertEquals(text, ContentId.parse(text).toString())
        }
    }

    @Test
    fun rejectsTextThatIsNotPluginKindName() {
        val malformed = listOf(
            "", "srd52", "srd52:monster", "srd52:monster/", "srd52:/goblin", ":monster/goblin",
            "SRD52:monster/goblin", "srd52:Monster/goblin", "srd52:monster/Goblin",
            "srd52:1kind/goblin", "srd52:monster/-goblin", "-srd52:monster/goblin",
            "srd52:monster/gob/lin", "srd52:mon:ster/goblin", "srd52:monster/gob lin",
            "srd52:monster/goblin\n", " srd52:monster/goblin", "srd52:monster/gob.lin",
        )
        for (text in malformed) assertNull(ContentId.parse(text), "\"$text\" should not parse")
    }

    @Test
    fun cannotBeBuiltAroundTheParserWithABadKindOrName() {
        val plugin = assertNotNull(PluginId.parse("srd52"))
        assertFailsWith<IllegalArgumentException> { ContentId(plugin, "Monster", "goblin") }
        assertFailsWith<IllegalArgumentException> { ContentId(plugin, "monster", "gob/lin") }
    }
}
