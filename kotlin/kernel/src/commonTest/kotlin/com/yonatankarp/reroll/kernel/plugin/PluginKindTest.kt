package com.yonatankarp.reroll.kernel.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import com.yonatankarp.reroll.kernel.PluginId

class PluginKindTest {
    // Rule: a value cannot be changed once built, so a caller's list is copied, not kept.
    @Test
    fun anAdventureKeepsItsPrecedenceWhenTheCallersListChanges() {
        val precedence = mutableListOf(PluginId.of("phb"), PluginId.of("srd52"))
        val adventure = PluginKind.Adventure(assertNotNull(SystemRequirement.parse("d6@^1")), precedence)
        precedence.reverse()
        precedence += PluginId.of("homebrew")
        assertEquals(listOf("phb", "srd52"), adventure.precedence.map { it.value })
    }
}
