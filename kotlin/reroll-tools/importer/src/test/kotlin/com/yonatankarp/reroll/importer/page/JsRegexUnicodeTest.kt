package com.yonatankarp.reroll.importer.page

import java.text.Normalizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A pattern under the u flag: general categories, and a character outside the BMP as one.
class JsRegexUnicodeTest {
    // Letters with accents and digits are words; a dragon and a non-breaking hyphen start none.
    @Test
    fun `letter and number categories in a class take accented letters and leave the rest`() {
        // Given
        val words = JsRegex("""[\p{L}\p{N}][\p{L}\p{N}'’-]*""", "gu")
        val expected = listOf("Élan", "vital’s", "3rd-rate", "dragon’s", "2d6", "x", "ok")

        // When
        val actual = words.regex.findAll("Élan vital’s 3rd-rate 🐉 dragon’s 2d6 ‑x — ok").map { it.value }.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mark category takes the accents a decomposed text has`() {
        // Given
        val marks = JsRegex("""\p{M}""", "gu")
        val expected = "Cafe Angstrom"

        // When
        val actual = marks.replace(Normalizer.normalize("Café Ångström", Normalizer.Form.NFD), "")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a category beside other members of a class and a negated category`() {
        // Given
        val capital = JsRegex("""^[\p{Lu}\d+]""", "u")
        val notCapital = JsRegex("""\P{Lu}""", "gu")
        val expected = listOf(true, true, false, true, "É_")

        // When
        val actual = listOf(
            capital.regex.containsMatchIn("Élan"),
            capital.regex.containsMatchIn("+5"),
            capital.regex.containsMatchIn("élan"),
            JsRegex("""^\p{Ll}""", "u").regex.containsMatchIn("ßeta"),
            notCapital.replace("Éa", "_"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any character under the u flag takes a character outside the bmp whole`() {
        // Given
        val expected = true

        // When
        val actual = JsRegex("a.b", "u").regex.matches("a𝒜b")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the u flag with the i flag is refused`() {
        // Given
        val expected = "Unsupported flags: iu"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { JsRegex("a", "iu") }.message

        // Then
        assertEquals(expected, actual)
    }
}
