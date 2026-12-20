package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD's Spell Scrolls as a run of the goblin ambush holds them: each with the spell reading it casts where the
// rules play that spell, and none where they do not play it yet.
class ShippedScrollsTest {
    @Test
    fun `of the five scrolls only magic missile's holds a spell the rules play`() {
        // Given
        val scrolls = listOf("magic-missile", "disintegrate", "teleport", "detect-magic", "magic-circle")
        val expected = mapOf(
            "magic-missile" to "srd52:spell/magic-missile",
            "disintegrate" to null,
            "teleport" to null,
            "detect-magic" to null,
            "magic-circle" to null,
        )

        // When
        val actual = scrolls.associateWith { scroll ->
            goblinAmbushRulebook.item(checkNotNull(ContentId.parse("srd52:item/spell-scroll-$scroll")))?.spell?.id?.toString()
        }

        // Then
        assertEquals(expected, actual)
    }
}
