package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// Every rule broken in the main code as Gradle's model holds it, reported together.
class GradleModelViolationsTest {
    @Test
    fun `a module left unread a refused edge and a borrowed source directory are all reported`() {
        // Given
        val modules = listOf("reroll-domain/kernel", "reroll-plugins/dnd", "reroll-adapters/input/bot")
        val dependencies = mapOf(
            "reroll-domain/kernel" to emptySet(),
            "reroll-plugins/dnd" to setOf("reroll-domain/kernel", "reroll-domain/story"),
        )
        val directories = mapOf(
            "reroll-domain/kernel" to setOf("reroll-domain/kernel/src/commonMain/kotlin"),
            "reroll-plugins/dnd" to setOf("reroll-plugins/dnd/src/commonMain/kotlin"),
            "reroll-adapters/input/bot" to setOf("reroll-application/usecase/src/commonMain/kotlin"),
        )
        val expected = listOf(
            "Gradle's project dependencies must be read for every module and no other: reroll-adapters/input/bot missing",
            "A rule system may depend only on the kernel: reroll-plugins/dnd -> reroll-domain/story",
            "A module's main code may come only from its own folder: " +
                "reroll-adapters/input/bot <- reroll-application/usecase/src/commonMain/kotlin",
        )

        // When
        val actual = gradleModelViolations(modules, dependencies, directories)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `source directories left unread are reported`() {
        // Given
        val modules = listOf("reroll-domain/kernel")
        val dependencies = mapOf("reroll-domain/kernel" to emptySet<String>())
        val directories = emptyMap<String, Set<String>>()
        val expected = listOf("Gradle's source directories must be read for every module and no other: reroll-domain/kernel missing")

        // When
        val actual = gradleModelViolations(modules, dependencies, directories)

        // Then
        assertEquals(expected, actual)
    }
}
