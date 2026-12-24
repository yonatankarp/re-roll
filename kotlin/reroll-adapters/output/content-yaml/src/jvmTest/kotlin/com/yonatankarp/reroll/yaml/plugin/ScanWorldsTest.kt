package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A root's worlds/ holds world plugins, scanned after rules/ and adventures/ and checked as they are.
class ScanWorldsTest {
    @Test
    fun `a world plugin in worlds is handed on naming no rule system`() {
        // Given
        val storage = aStorage {
            plugin("main/rules/book")
            world("main/worlds/realm", version = "1.2.0")
        }
        val expected = listOf("book 1.0.0 d6", "realm 1.2.0 none")

        // When
        val actual = storage.scan("main").installed.map { "${it.id} ${it.version} ${it.system?.system ?: "none"}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin in worlds that is not a world is told and not handed on`() {
        // Given
        val storage = aStorage { plugin("main/worlds/book") }
        val expected = listOf(issue("book", "main/worlds/book/plugin.yaml", "kind \"rules\" does not belong in worlds/"))

        // When
        val actual = storage.scan("main").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin in worlds is checked as any plugin is`() {
        // Given
        val storage = aStorage {
            world("main/worlds/realm")
            file("main/worlds/realm/places/run.sh")
        }
        val expected = listOf(issue("realm", "main/worlds/realm/places/run.sh", "file type is not allowed"))

        // When
        val actual = storage.scan("main").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin with the id of a rules plugin is a later copy`() {
        // Given
        val storage = aStorage {
            plugin("main/rules/realm")
            world("main/worlds/realm", version = "2.0.0")
        }
        val expected = listOf(issue("realm", "main/worlds/realm/plugin.yaml", "duplicate plugin id, also at main/rules/realm"))

        // When
        val actual = storage.scan("main").issues()

        // Then
        assertEquals(expected, actual)
    }
}
