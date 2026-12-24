package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

private const val NO_SUCH_KIND = "kind: must be one of \"rules\", \"adventure\", \"world\""

private val A_WORLD = tomeWith("kind", "kind: world").replace("system: d6@^1\n", "")

// The kind says which keys a manifest may have, so it is read first, and nothing else is read without one.
class ManifestKindTest {
    @Test
    fun `a manifest of no known kind is told only that`() {
        // Given
        val expected = listOf(
            tomeWithout("kind"),
            tomeWith("kind", "kind: system"),
            tomeWith("kind", "kind: 3"),
            tomeWith("kind", "kind: Rules"),
            tomeWith("kind", "kind: system").replace("id: tome", "id: Tome"),
        ).associateWith { listOf(NO_SUCH_KIND) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest of each kind reads as that kind`() {
        // Given
        val expected = mapOf(
            TOME to listOf("tome", "rules", "1.0.0", "^1", "d6@^1"),
            tomeWith("kind", "kind: adventure") to listOf("tome", "adventure", "1.0.0", "^1", "d6@^1"),
            A_WORLD to listOf("tome", "world", "1.0.0", "^1"),
        )

        // When
        val actual = expected.keys.associateWith(::keptOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world names no rule system`() {
        // Given
        val expected = mapOf(
            tomeWith("kind", "kind: world") to listOf("unknown key \"system\""),
            A_WORLD.replace("distribution", "precedence: [tome]\ndistribution") to
                listOf("unknown key \"precedence\""),
            A_WORLD.replace("1.0.0", "x") to listOf("version: must be x.y.z"),
        )

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world keeps its version, its SDK and the worlds it requires`() {
        // Given
        val world = A_WORLD.replace("distribution", "requires:\n  - plugin: realm\n    version: ^2\ndistribution")
        val expected = listOf("tome", "world", "1.0.0", "^1", "realm ^2")

        // When
        val actual = keptOf(world)

        // Then
        assertEquals(expected, actual)
    }
}
