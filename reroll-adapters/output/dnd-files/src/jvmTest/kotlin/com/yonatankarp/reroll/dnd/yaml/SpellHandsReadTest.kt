package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether casting a spell takes a hand, read from its components: one with a Somatic or a Material component does, one
// spoken alone does not. A Material component's words in brackets are not read for a component. Whether it has a
// Material component is read beside it, costly or not, and its components are no longer told.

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

    @Test
    fun `light and bless have a material component, costly or not, and fire bolt has none`() {
        // Given
        val rows = mapOf(
            "light, a material component with no cost" to "srd52:spell/light",
            "bless, a costly holy symbol" to "srd52:spell/bless",
            "fire bolt, verbal and somatic" to "srd52:spell/fire-bolt",
        )
        val expected = mapOf(
            "light, a material component with no cost" to true,
            "bless, a costly holy symbol" to true,
            "fire bolt, verbal and somatic" to false,
        )

        // When
        val actual = rows.eachRead { shipped<SpellEntry>(it).spell?.materialComponent }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a spell's components are not told as not played`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = listOf("srd52:spell/light", "srd52:spell/fire-bolt", "srd52:spell/healing-word")
            .flatMap { shipped<SpellEntry>(it).notPlayed }.filter { it.at == "components" }

        // Then
        assertEquals(expected, actual)
    }
}
