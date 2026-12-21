package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// What a replacement replaces, and how its text is read.
class JsRegexReplaceTest {
    @Test
    fun `without the g flag only the first match is replaced`() {
        // Given
        val expected = "Bite. Claw."

        // When
        val actual = JsRegex("claw", "i").replace("Claw. Claw.", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the g flag every match is replaced`() {
        // Given
        val expected = "Bite. Bite."

        // When
        val actual = JsRegex("claw", "gi").replace("Claw. Claw.", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    // $9 names no group, so it is itself; $10 is group 1 then a 0, there being no group 10.
    @Test
    fun `a replacement's dollar signs name the match its groups and the text around it`() {
        // Given
        val dice = JsRegex("""(\d)d(\d)""")
        val expected = "[2d6] 6 of 2 $   fire $9 20 fire"

        // When
        val actual = dice.replace("2d6 fire", "[$&] $2 of $1 $$ $` $' $9 $10")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replacement names a named group and a name no group has is nothing`() {
        // Given
        val dice = JsRegex("""(?<count>\d)d(?<die>\d)""")
        val expected = "6x2 . fire"

        // When
        val actual = dice.replace("2d6 fire", "$<die>x$<count> $<none>.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a named group in a replacement is itself where the pattern names no group`() {
        // Given
        val dice = JsRegex("""(\d)d(\d)""")
        val expected = "$<die> fire"

        // When
        val actual = dice.replace("2d6 fire", "$<die>")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a backslash in a replacement is itself`() {
        // Given
        val expected = """a\b"""

        // When
        val actual = JsRegex("-").replace("a-b", """\""")

        // Then
        assertEquals(expected, actual)
    }
}
