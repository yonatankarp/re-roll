package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// The validator's findings on slices 0 and 1: what JavaScript's RegExp does in Node 26 and JsRegex did not.
class JsRegexValidatorTest {
    // "a".replace(/[a-z]*/g, "<$&>") is "<a><>": after the match that ends the text, the empty match there counts too.
    @Test
    fun `a global replacement also replaces an empty match at the end of the text`() {
        // Given
        val expected = "<a><>"

        // When
        val actual = JsRegex("[a-z]*", "g").replace("a", "<$&>")

        // Then
        assertEquals(expected, actual)
    }

    // /\bDC/.exec("éDC").index is 2: a combining mark is no word character, so a boundary stands after it.
    @Test
    fun `a word boundary stands between a combining mark and a letter`() {
        // Given
        val expected = 2

        // When
        val actual = JsRegex("""\bDC""").regex.find("éDC")?.range?.first

        // Then
        assertEquals(expected, actual)
    }

    // "b8".replace(/(a)|b\1/g, "<$&>") is "<b>8": a back reference to a group that took no part matches the empty text.
    @Test
    fun `a back reference to a group that took no part matches the empty text`() {
        // Given
        val expected = "<b>8"

        // When
        val actual = JsRegex("""(a)|b\1""", "g").replace("b8", "<$&>")

        // Then
        assertEquals(expected, actual)
    }

    // /(?:(a)|b)+\1/.exec("ab") is "ab" at 0: each repetition clears the groups inside it, so after "b" group 1 took no
    // part and \1 matches the empty text. Java keeps the "a" from the repetition before and cannot clear it, so a
    // group that may repeat with a capture inside is refused rather than read another way.
    @Test
    fun `a back reference after a repeated group that holds a capture is refused`() {
        // Given
        val expected = true

        // When
        val actual = runCatching { JsRegex("""(?:(a)|b)+\1""") }.isFailure

        // Then
        assertEquals(expected, actual)
    }

    // /\8/.exec("x8").index is 1: with no eighth group, \8 is the digit itself.
    @Test
    fun `an escaped eight with no eighth group is the digit`() {
        // Given
        val expected = 1

        // When
        val actual = JsRegex("""\8""").regex.find("x8")?.range?.first

        // Then
        assertEquals(expected, actual)
    }
}
