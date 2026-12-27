package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Monster families and lairs read from where a book nests them.
class FamilyLinksTest {
    // The hounds hold both stat blocks; their lair, under the family, is the one that prints in-lair numbers; the
    // spirits, with none of their own, list one by name and a family as "(all)", each once; the Matron's lair is the
    // person named, the monster's name lacking "The"; the ruins hold the crawler below them; another book's family is
    // left out.
    @Test
    fun `each family's members and each lair's owners are read by entity`() {
        // Given
        val expected = linkedMapOf(
            "ashfall:monster-family/cinder-hounds" to listOf("ashfall:monster/cinder-hound", "ashfall:monster/elder-cinder-hound"),
            "ashfall:lair/cinder-hound-lair" to listOf("ashfall:monster/elder-cinder-hound"),
            "ashfall:monster-family/ash-spirits" to listOf("srd52:monster/soot-wraith", "ashfall:monster-family/embers"),
            "ashfall:monster-family/embers" to listOf("ashfall:monster/ember-imp"),
            "ashfall:lair/grey-matrons-lair" to listOf("ashfall:npc/grey-matron"),
            "ashfall:lair/ruins" to listOf("ashfall:monster/ash-crawler"),
        )

        // When
        val actual = familyLinks("ashfall", ashfallHeadings(), ashfallLook())

        // Then
        assertEquals(expected.toList(), actual.toList())
    }
}
