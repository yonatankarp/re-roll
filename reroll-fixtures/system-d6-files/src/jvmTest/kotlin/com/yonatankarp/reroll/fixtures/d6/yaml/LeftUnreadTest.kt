package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.kernel.content.Issue
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The rules b, whose rulings folder holds a file that is no list, and the adventure a, requiring b, of one scene.
private fun aBookWithRulings(): Path {
    val storage = Files.createTempDirectory("shelf").toRealPath()
    mapOf(
        "plugins/rules/b/plugin.yaml" to "id: b\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: shipped\n",
        "plugins/rules/b/rulings/core.yaml" to "not: a list\n",
        "plugins/adventures/a/plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\n" +
            "requires:\n  - { plugin: b, version: ^1 }\ndistribution: shipped\n",
        "plugins/adventures/a/adventure.yaml" to "title: T\nstartScene: start\n",
        "plugins/adventures/a/scenes.yaml" to "- { id: start, text: S }\n",
    ).forEach { (path, text) -> storage.resolve(path).also { it.parent.createDirectories() }.writeText(text) }
    return storage
}

// A rules plugin's rulings are lore of a world kind, which d6 leaves unread.
class LeftUnreadTest {
    @Test
    fun `a rules plugin's rulings are left unread and refuse nothing`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = aBookWithRulings().told()

        // Then
        assertEquals(expected, actual)
    }
}
