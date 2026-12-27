package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// What was read from Gradle's model, refused when it is not every module the build describes and no other.
class UnreadTest {
    private val modules = listOf("reroll-domain/kernel", "reroll-domain/story", "reroll-app/desktop")

    @Test
    fun `what gradle wrote for every module and no other passes`() {
        // Given
        val read = mapOf(
            "reroll-domain/kernel" to emptySet(),
            "reroll-domain/story" to setOf("reroll-domain/kernel"),
            "reroll-app/desktop" to setOf("reroll-domain/story"),
        )
        val expected = emptyList<String>()

        // When
        val actual = unread(modules, read, "project dependencies")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a module missing from what gradle wrote is refused rather than left unchecked`() {
        // Given
        val read = mapOf("reroll-domain/kernel" to emptySet(), "reroll-domain/story" to setOf("reroll-domain/kernel"))
        val expected = listOf("Gradle's project dependencies must be read for every module and no other: reroll-app/desktop missing")

        // When
        val actual = unread(modules, read, "project dependencies")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing written at all is refused for every module`() {
        // Given
        val read = emptyMap<String, Set<String>>()
        val expected = listOf(
            "Gradle's source directories must be read for every module and no other: " +
                "reroll-domain/kernel missing; reroll-domain/story missing; reroll-app/desktop missing",
        )

        // When
        val actual = unread(modules, read, "source directories")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a module gradle wrote that the build does not describe is refused`() {
        // Given
        val read = mapOf(
            "reroll-domain/kernel" to emptySet(),
            "reroll-domain/story" to emptySet(),
            "reroll-app/desktop" to emptySet(),
            "reroll-tools/architecture" to emptySet<String>(),
        )
        val expected = listOf(
            "Gradle's project dependencies must be read for every module and no other: reroll-tools/architecture not a module",
        )

        // When
        val actual = unread(modules, read, "project dependencies")

        // Then
        assertEquals(expected, actual)
    }
}
