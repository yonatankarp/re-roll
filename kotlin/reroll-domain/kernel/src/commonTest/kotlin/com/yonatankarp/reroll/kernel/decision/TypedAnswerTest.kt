package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val SUGGESTED = Option(Option.Id("Ash"), "Ash")

private fun aNameAsked(text: TextAnswer? = TextAnswer("Name", 40)) =
    Decision("name", ActorId.PLAYER, "What is your character's name?", listOf(SUGGESTED), Resume(::Picked), text = text)

class TypedAnswerTest {
    // Typed text is stored as it was entered, so it is taken only trimmed, not empty, short enough and printable: a
    // character of Unicode's "Other" category is refused wherever it stands, a pair of surrogates read as the one
    // character it makes, and a space within the text is kept.
    @Test
    fun `takes typed text only trimmed, not empty, short enough and printable`() {
        // Given
        val typed = listOf(
            "Bob" to true,
            "" to false,
            " Bob" to false,
            "Bob " to false,
            "B ob" to true,
            "a".repeat(40) to true,
            "a".repeat(41) to false,
            "Bob\tX" to false,
            "Bob\nX" to false,
            "Bob​X" to false,
            "Bob " to false,
            " Bob" to false,
            "Zoë" to true,
            "Bob" to false,
            "﻿Bob" to false,
            "Bob " to false,
            "Bob\u0085X" to false,
            "Bob " to false,
            "Bob　X" to true,
            "\ud800" to false,
        )
        val expected = typed

        // When
        val actual = typed.map { (text, _) -> text to TextAnswer("Name", 40).takes(text) }

        // Then
        assertEquals(expected, actual)
    }

    // The limit counts what the text is stored as: a character past the basic plane takes two.
    @Test
    fun `counts a character past the basic plane as two towards the limit`() {
        // Given
        val laugh = "😀"
        val expected = listOf(false, true)

        // When
        val actual = listOf(TextAnswer("Name", 1).takes(laugh), TextAnswer("Name", 2).takes(laugh))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `takes text typed in place of the options where the decision asks for it`() {
        // Given
        val expected = mapOf("Ash" to true, "Bob" to true, " Bob" to false)

        // When
        val actual = listOf("Ash", "Bob", " Bob").associateWith { aNameAsked().takes(Option.Id(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `takes no typed text where the decision asks for none`() {
        // Given
        val expected = mapOf("Ash" to true, "Bob" to false)

        // When
        val actual = listOf("Ash", "Bob").associateWith { aNameAsked(text = null).takes(Option.Id(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // Typed text is no option: what is offered stays the options alone.
    @Test
    fun `counts typed text as no option offered`() {
        // Given
        val expected = false

        // When
        val actual = aNameAsked().accepts(Option.Id("Bob"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hands typed text to the resume as it was typed`() {
        // Given
        val expected = Picked(Option.Id("Bob of the Hills"))

        // When
        val actual = aNameAsked().answered(Option.Id("Bob of the Hills"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `refuses to resume from text it does not take`() {
        // Given
        val expected = "Decision name has no option \"Bob \""

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aNameAsked().answered(Option.Id("Bob ")) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `refuses a typed answer with no label or no room for a character`() {
        // Given
        val expected = listOf("A typed answer needs a label", "A typed answer takes 1 character or more, not 0")

        // When
        val actual = listOf({ TextAnswer(" ", 40) }, { TextAnswer("Name", 0) })
            .map { assertFailsWith<IllegalArgumentException> { it() }.message }

        // Then
        assertEquals(expected, actual)
    }

    // A run waiting on a decision compares by what it waits on, typing included.
    @Test
    fun `two decisions alike but for whether they take typed text are not equal`() {
        // Given
        val expected = listOf(false, false)

        // When
        val actual = listOf(aNameAsked() == aNameAsked(text = null), aNameAsked() == aNameAsked(TextAnswer("Name", 30)))

        // Then
        assertEquals(expected, actual)
    }
}
