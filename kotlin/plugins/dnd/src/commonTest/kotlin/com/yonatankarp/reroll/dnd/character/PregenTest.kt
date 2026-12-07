package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val FIGHTER_ID = Pregen.Id(requireNotNull(ContentId.parse("srd52:pregen/fighter")))

class PregenTest {
    @Test
    fun `a pregen with no name is refused`() {
        // Given
        val expected = "Pregen srd52:pregen/fighter needs a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Pregen(FIGHTER_ID, " ", fighterPregen(1).built(), emptyList())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen keeps its own copy of its equipment`() {
        // Given
        val equipment = mutableListOf(srdItem("longsword"))
        val pregen = Pregen(FIGHTER_ID, "Human Fighter", fighterPregen(1).built(), equipment)
        val expected = listOf(srdItem("longsword"))

        // When
        equipment += srdItem("shield")
        val actual = pregen.equipment

        // Then
        assertEquals(expected, actual)
    }
}
