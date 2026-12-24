package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.library.LibrarySection
import com.yonatankarp.reroll.importer.library.libraryHtml
import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// A 2014 book's features read from its library, for a book whose saved page is gone: a bold line printed right above a
// table is the table's caption, and it stays in the feature's text where the book prints it.
class LibraryFeatureCaptionsTest {
    // An invented wizard subclass as its library's chapter file holds it, each feature a `####` section.
    private val lanternWeaving = LibrarySection(
        """
        ## Wizards

        ### Lantern Weaving

        Lantern weavers trace light into sigils.

        #### Lantern Sigil

        Starting at 2nd level, you trace a sigil of glowing thread.

        Roll on the table below to see its hue.

        **Sigil Hues**

        | d4 | Hue |
        | --- | --- |
        | 1 | Amber |
        | 2 | Teal |
        | 3 | Rust |
        | 4 | Pearl |

        #### Bright Ward

        At 6th level, your sigil shields you.

        | Level | Ward |
        | --- | --- |
        | 6 | 2 |
        | 10 | 4 |

        #### Twin Glow

        At 10th level, you weave two sigils.

        **First Glow**

        | d2 | Glow |
        | --- | --- |
        | 1 | Soft |
        | 2 | Warm |

        Then you weave the second.

        **Second Glow**

        | d2 | Glow |
        | --- | --- |
        | 1 | Harsh |
        | 2 | Cold |

        #### Lantern Mastery

        At 14th level, your light never fails.
        """.trimIndent(),
        "",
    )

    private fun textOf(feature: String): String {
        val page = libraryHtml("The Lantern Guide", listOf(lanternWeaving))
        val entry = parseFeaturesFromHtml(page, "lantern").single { it.slug == feature }.entry as Value.Mapping
        return (entry["text"] as Value.Text).text
    }

    @Test
    fun `a bold line above a feature's table stays in its text just before the table`() {
        // Given
        val expected = listOf(
            "Starting at 2nd level, you trace a sigil of glowing thread.",
            "Roll on the table below to see its hue.",
            "Sigil Hues",
            "d4 | Hue",
            "1 | Amber",
            "2 | Teal",
            "3 | Rust",
            "4 | Pearl",
        ).joinToString("\n")

        // When
        val actual = textOf("wizard-lantern-weaving-lantern-sigil")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's table with no bold line above it reads as before`() {
        // Given
        val expected = listOf(
            "At 6th level, your sigil shields you.",
            "Level | Ward",
            "6 | 2",
            "10 | 4",
        ).joinToString("\n")

        // When
        val actual = textOf("wizard-lantern-weaving-bright-ward")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two tables in one feature each keep their own bold line`() {
        // Given
        val expected = listOf(
            "At 10th level, you weave two sigils.",
            "First Glow",
            "d2 | Glow",
            "1 | Soft",
            "2 | Warm",
            "Then you weave the second.",
            "Second Glow",
            "d2 | Glow",
            "1 | Harsh",
            "2 | Cold",
        ).joinToString("\n")

        // When
        val actual = textOf("wizard-lantern-weaving-twin-glow")

        // Then
        assertEquals(expected, actual)
    }
}
