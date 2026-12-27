package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.yaml.toldOf
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// An entry that names the older edition's entry it reprints: the name checked as an id and not kept, the entry still
// playing. Leaving reprinted entries out of what plays waits for content that has them.
class ReprintPlayedTest {
    private val file = "equipment/e.yaml"

    private fun aSpear(reprint: String) =
        "- { id: 'a:item/spear', name: Spear, type: weapon, category: simple, damage: { dice: 1d6, type: piercing }, " +
            "mastery: sap, reprint: $reprint }\n"

    @Test
    fun `an entry that reprints another still plays`() {
        // Given
        val expected = true

        // When
        val actual = rulebookWith(mapOf(file to aSpear("'a:item/old-spear'"))).weapon(requireNotNull(ContentId.parse("a:item/spear"))) != null

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reprint that names no id is refused`() {
        // Given
        val expected = listOf("0.reprint: must look like plugin:kind/name")

        // When
        val actual = toldOf(file, aSpear("'not an id'").removePrefix("- ").trimEnd())

        // Then
        assertEquals(expected, actual)
    }
}
