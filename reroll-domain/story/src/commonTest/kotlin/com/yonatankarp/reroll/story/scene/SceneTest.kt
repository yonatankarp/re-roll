package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.flagIs
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SceneTest {
    // A scene with a choice id taken twice can't be built, and says so of the first id it meets again. Choices
    // without an id are known by their place, so any number of them is fine.
    @Test
    fun `two choices cannot share an id`() {
        // Given
        val expected = mapOf(
            listOf("a", "a", "b") to "Scene hall: duplicate choice id \"a\"",
            listOf("a", "b", "a") to "Scene hall: duplicate choice id \"a\"",
            listOf("b", "a", "a") to "Scene hall: duplicate choice id \"a\"",
            listOf("a", "b", "b", "a") to "Scene hall: duplicate choice id \"b\"",
            listOf("c", "b", "a", "b") to "Scene hall: duplicate choice id \"b\"",
            listOf("a", "b", "a", "b") to "Scene hall: duplicate choice id \"a\"",
            listOf("a", "b", "c") to null,
            listOf(null, null, "a") to null,
            listOf(null, null, null) to null,
        )

        // When
        val actual = expected.keys.associateWith { ids ->
            val choices = ids.map { choice(goto("hall"), id = it) }
            refusal { Scene(sceneId("hall"), "A room", emptyList(), choices) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // A check choice's id is taken like a direct choice's, whichever of the two comes first, and two choices of
    // either kind with different ids are fine.
    @Test
    fun `a check choice shares its scenes ids with every other choice`() {
        // Given
        fun direct(id: String) = choice(goto("attic"), id = id)
        fun check(id: String) = check("hit" to effects(goto("attic")), id = id)
        val taken = "Scene hall: duplicate choice id \"a\""
        val rows = mapOf(
            "direct a, check a" to (taken to listOf(direct("a"), check("a"))),
            "check a, direct a" to (taken to listOf(check("a"), direct("a"))),
            "check a, check a" to (taken to listOf(check("a"), check("a"))),
            "direct a, check b" to (null to listOf(direct("a"), check("b"))),
            "check a, check b" to (null to listOf(check("a"), check("b"))),
        )
        val expected = rows.mapValues { it.value.first }

        // When
        val actual =
            rows.mapValues { (_, row) -> refusal { Scene(sceneId("hall"), "A room", emptyList(), row.second) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its choices when the callers list changes`() {
        // Given
        val expected = choice(goto("hall"), id = "a")
        val choices = mutableListOf(expected)
        val scene = Scene(sceneId("hall"), "A room", emptyList(), choices)

        // When
        choices += choice(goto("hall"), id = "a")
        choices.removeFirst()
        val actual = scene.choices.single()

        // Then
        assertSame(expected, actual)
    }

    // A scene's text has at least one character.
    @Test
    fun `a scene says something`() {
        // Given
        val expected = mapOf("" to "Scene hall needs a text", " " to null, "Dust" to null)

        // When
        val actual = expected.keys.associateWith { text ->
            refusal { Scene<Nothing, Nothing, Nothing>(sceneId("hall"), text, emptyList(), emptyList()) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Each of a scene's other texts has at least one character. Its condition has no way to be left out.
    @Test
    fun `what a scene reads as instead says something`() {
        // Given
        val expected = mapOf("" to "A scene's other text can't be empty", " " to null, "Dust" to null)

        // When
        val actual = expected.keys.associateWith { refusal { Scene.TextVariant(flagIs("lit"), it) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its other texts when the callers list changes`() {
        // Given
        val expected = Scene.TextVariant(flagIs("lit"), "Lit")
        val texts = mutableListOf(expected)
        val scene = Scene<Nothing, Nothing, Nothing>(sceneId("hall"), "Dark", texts, emptyList())

        // When
        texts += Scene.TextVariant(flagIs("lit"), "Added")
        texts.removeFirst()
        val actual = scene.textVariants.single()

        // Then
        assertSame(expected, actual)
    }
}
