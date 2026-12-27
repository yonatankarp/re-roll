package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// The plugins a source holds, what a store's packages are checked against, read across its roots each time it is asked.
class InstalledPluginsTest {
    @Test
    fun `every plugin of every kind across the roots is listed once`() {
        // Given
        val storage = aStorage {
            manifest("main/adventures/tale")
            manifest("main/rules/road-rules")
            manifest("books/adventures/lantern-road")
            manifest("books/rules/road-rules")
        }
        val expected = setOf("tale", "road-rules", "lantern-road").map(PluginId::of).toSet()

        // When
        val actual = storage.source("main", "books").plugins()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin installed after the source was asked is listed the next time`() {
        // Given
        val storage = aStorage { manifest("main/adventures/tale") }
        val source = storage.source("main")
        val before = source.plugins()
        storage.manifest("main/adventures/lantern-road")
        val expected = setOf(PluginId.of("tale")) to setOf("tale", "lantern-road").map(PluginId::of).toSet()

        // When
        val actual = before to source.plugins()

        // Then
        assertEquals(expected, actual)
    }
}
