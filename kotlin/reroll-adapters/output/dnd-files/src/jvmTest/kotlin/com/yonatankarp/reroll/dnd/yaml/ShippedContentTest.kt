package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

class ShippedContentTest {
    @Test
    fun `every entry the srd ships in each folder plays`() {
        // Given
        val expected = mapOf(
            "backgrounds" to 4,
            "classes" to 12,
            "companions" to 4,
            "conditions" to 15,
            "diseases" to 3,
            "equipment" to 205,
            "feats" to 20,
            "features" to 294,
            "monsters" to 332,
            "pregens" to 4,
            "species" to 9,
            "spells" to 339,
            "subclasses" to 12,
        )

        // When
        val actual = expected.keys.associateWith { folder -> shippedIds(folder).count { shippedLibrary.entry(it) != null } }

        // Then
        assertEquals(expected, actual)
    }
}
