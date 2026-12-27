package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// A pregen is named by its id, which the rulebook holds once: built twice under one id it is the same pregen.

private fun pregenId(name: String) = Pregen.Id(requireNotNull(ContentId.parse("srd52:pregen/$name")))

private fun theFighter(id: Pregen.Id = pregenId("fighter")) =
    Pregen(id, "Human Fighter", fighterPregen(1).built(), listOf(srdItem("longsword")))

class PregenSamenessTest {
    @Test
    fun `the fighter built twice is the same pregen`() {
        // Given
        val expected = theFighter()
        val expectedHash = expected.hashCode()

        // When
        val actual = theFighter()
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `the fighter's build under another id is another pregen`() {
        // Given
        val expected = theFighter()

        // When
        val actual = theFighter(pregenId("champion"))

        // Then
        assertNotEquals(expected, actual)
    }
}
