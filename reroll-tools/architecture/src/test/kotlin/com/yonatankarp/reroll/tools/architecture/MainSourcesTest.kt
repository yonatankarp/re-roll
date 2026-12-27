package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// Which main source directories, as Gradle holds them, are refused for lying outside their module.
class MainSourcesTest {
    @Test
    fun `a module may compile its own sources and what its build generates`() {
        // Given
        val sources = mapOf(
            "reroll-adapters/input/ui-compose" to setOf(
                "reroll-adapters/input/ui-compose/src/commonMain/kotlin",
                "reroll-adapters/input/ui-compose/build/generated/compose/resourceGenerator/kotlin/commonResClass",
            ),
            "third-party/concentus" to setOf("third-party/concentus/src/main/java"),
        )
        val expected = emptyList<String>()

        // When
        val actual = MainSources(sources).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a module may not compile another modules main sources as its own`() {
        // Given
        val sources = mapOf(
            "reroll-adapters/input/bot" to setOf(
                "reroll-adapters/input/bot/src/commonMain/kotlin",
                "reroll-application/usecase/src/commonMain/kotlin",
            ),
        )
        val expected = listOf(
            "A module's main code may come only from its own folder: reroll-adapters/input/bot <- reroll-application/usecase/src/commonMain/kotlin",
        )

        // When
        val actual = MainSources(sources).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sibling module whose name starts with the modules own is outside it`() {
        // Given
        val sources = mapOf("reroll-plugins/dnd" to setOf("reroll-plugins/dnd-files/src/commonMain/kotlin"))
        val expected = listOf(
            "A module's main code may come only from its own folder: reroll-plugins/dnd <- reroll-plugins/dnd-files/src/commonMain/kotlin",
        )

        // When
        val actual = MainSources(sources).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a directory that climbs out of its module is outside it`() {
        // Given
        val sources = mapOf(
            "reroll-domain/kernel" to setOf("reroll-domain/kernel/../story/src/commonMain/kotlin", "../elsewhere/src"),
        )
        val expected = listOf(
            "A module's main code may come only from its own folder: " +
                "reroll-domain/kernel <- ../elsewhere/src; reroll-domain/kernel <- reroll-domain/kernel/../story/src/commonMain/kotlin",
        )

        // When
        val actual = MainSources(sources).violations

        // Then
        assertEquals(expected, actual)
    }
}
