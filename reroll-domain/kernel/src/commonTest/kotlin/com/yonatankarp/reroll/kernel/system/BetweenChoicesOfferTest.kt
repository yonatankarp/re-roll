package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What a rule system offers between a scene's choices: a rest, offered under "rest:" and named by one word, and an
// action from a sheet, named by its kind and its subject with a colon between, so neither is taken for a scene's own
// choice.

/** What a rest or an action at the inn does: mending the party by [hp]. */
private data class Mend(val hp: Int) : SystemEffect {
    override val references: List<ContentId> get() = emptyList()
}

class BetweenChoicesOfferTest {
    @Test
    fun `a rest is offered among a scene's options under rest and its own id, in its own words`() {
        // Given
        val nap = RestOption(Option(Option.Id("nap"), "Take a nap"), Mend(2), "Mend a little")
        val expected = Option(Option.Id("rest:nap"), "Take a nap")

        // When
        val actual = nap.offered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest named by more than one word is refused`() {
        // Given
        val expected = "A rest's id is one word, not \"long nap\""

        // When
        val actual = assertFailsWith<IllegalArgumentException> { RestOption(Option(Option.Id("long nap"), "Take a long nap"), Mend(8)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest named by a word with a tab or a line break in it is refused`() {
        // Given
        val expected = listOf("A rest's id is one word, not \"long\tnap\"", "A rest's id is one word, not \"nap\n\"")

        // When
        val actual = listOf("long\tnap", "nap\n").map { id ->
            assertFailsWith<IllegalArgumentException> { RestOption(Option(Option.Id(id), "Take a nap"), Mend(1)) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action named by its kind and its subject is offered as named, by default whatever time the scene leaves`() {
        // Given
        val expected = listOf("polish:boots", "Polish the boots", "false")

        // When
        val polish = SceneAction(Option(Option.Id("polish:boots"), "Polish the boots"), Mend(1))
        val actual = listOf(polish.option.id.value, polish.option.label, polish.needsRest.toString())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action named with no colon, as a scene's own choice is, is refused`() {
        // Given
        val expected = "A scene action's id holds a colon, not \"polish\""

        // When
        val actual = assertFailsWith<IllegalArgumentException> { SceneAction(Option(Option.Id("polish"), "Polish"), Mend(1)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
