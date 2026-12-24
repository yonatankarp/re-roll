package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test

// Whether casting a spell takes a hand, read from its components: one with a Somatic or a Material component does, one
// spoken alone does not. A Material component's words in brackets are not read for a component.

class SpellHandsReadTest {
    @Test
    fun `fire bolt and light take a hand, healing word spoken alone does not`() {
        // Given
        val rows = mapOf(
            "fire bolt, verbal and somatic" to "srd52:spell/fire-bolt",
            "light, verbal and a material component in brackets" to "srd52:spell/light",
            "healing word, verbal alone" to "srd52:spell/healing-word",
        )
        val expected = mapOf(
            "fire bolt, verbal and somatic" to true,
            "light, verbal and a material component in brackets" to true,
            "healing word, verbal alone" to false,
        )

        // When
        val actual = rows.eachRead { shipped<SpellEntry>(it).spell?.takesAHand }

        // Then
        assertRows(expected, actual)
    }
}
