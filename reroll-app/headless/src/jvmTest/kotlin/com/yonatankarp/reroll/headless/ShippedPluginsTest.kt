package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// The plugins the game holds as it ships, which tell the Store what is installed already.
class ShippedPluginsTest {
    @Test
    fun `the plugins held are every plugin shipped, adventures and rules alike`() {
        // Given
        val expected = setOf("goblin-ambush", "haunted-house", "srd52").map(PluginId::of).toSet()

        // When
        val actual = dndAdventures(repository, listOf(DND_PLUGINS)).plugins()

        // Then
        assertEquals(expected, actual)
    }
}
