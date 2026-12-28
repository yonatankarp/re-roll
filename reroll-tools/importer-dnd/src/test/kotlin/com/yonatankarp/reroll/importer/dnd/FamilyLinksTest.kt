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

    // The wing holds both hounds its one section states; its heading is its own lair too, which is theirs, whatever a
    // later heading that only mentions the lair holds.
    @Test
    fun `a heading that states several entries counts as each of them`() {
        // Given
        val headings = listOf(
            Placed("0001-a.md", 2, "Kennel Wing", entities = listOf("ashfall:lair/kennel", "ashfall:monster-family/hounds")),
            Placed("0002-b.md", 3, "Hound and Pup", entities = listOf("ashfall:monster/hound", "ashfall:monster/pup")),
            Placed("0003-c.md", 2, "On Lairs", entities = listOf("ashfall:rule-term/lair", "ashfall:lair/kennel")),
        )
        val both = listOf("ashfall:monster/hound", "ashfall:monster/pup")
        val expected = listOf("ashfall:lair/kennel" to both, "ashfall:monster-family/hounds" to both)

        // When
        val actual = familyLinks("ashfall", headings, Look({ false }, { null }, emptyList())).toList()

        // Then
        assertEquals(expected, actual)
    }

    // The embers' heading is told as a rules term and states their family beside it.
    @Test
    fun `a family listed whole is found by any entry its heading states`() {
        // Given
        val headings = listOf(
            Placed("0001-a.md", 2, "Spirits", "Embers (all)", listOf("ashfall:monster-family/spirits")),
            Placed("0002-b.md", 2, "Embers", entities = listOf("ashfall:rule-term/embers", "srd52:monster-family/embers")),
        )
        val expected = listOf("ashfall:monster-family/spirits" to listOf("srd52:monster-family/embers"))

        // When
        val actual = familyLinks("ashfall", headings, Look({ false }, { null }, emptyList())).toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a family told by a heading that holds nothing takes no members from one that only states it`() {
        // Given
        val headings = listOf(
            Placed("0001-a.md", 2, "Hounds", entities = listOf("ashfall:monster-family/hounds")),
            Placed("0002-b.md", 2, "On Beasts", entities = listOf("ashfall:rule-term/beasts", "ashfall:monster-family/hounds")),
            Placed("0003-c.md", 3, "Hound", entities = listOf("ashfall:monster/hound")),
        )
        val expected = listOf("ashfall:monster-family/hounds" to emptyList<String>())

        // When
        val actual = familyLinks("ashfall", headings, Look({ false }, { null }, emptyList())).toList()

        // Then
        assertEquals(expected, actual)
    }

    // The hounds' overview above their section and their history and their lair's actions below it are told as them too.
    @Test
    fun `a family and a lair keep what their own section holds when other headings are told as them`() {
        // Given
        val headings = listOf(
            Placed("0001-a.md", 2, "Hounds at a Glance", entities = listOf("ashfall:monster-family/hounds")),
            Placed("0002-b.md", 2, "Hounds", entities = listOf("ashfall:monster-family/hounds")),
            Placed("0003-c.md", 3, "Hound", entities = listOf("ashfall:monster/hound")),
            Placed("0004-d.md", 3, "Kennel", entities = listOf("ashfall:lair/kennel")),
            Placed("0004-d.md", 4, "Lair Actions", entities = listOf("ashfall:lair/kennel")),
            Placed("0005-e.md", 2, "History of the Hounds", entities = listOf("ashfall:monster-family/hounds")),
        )
        val expected = listOf("ashfall:monster-family/hounds" to listOf("ashfall:monster/hound"), "ashfall:lair/kennel" to listOf("ashfall:monster/hound"))

        // When
        val actual = familyLinks("ashfall", headings, Look({ false }, { null }, emptyList())).toList()

        // Then
        assertEquals(expected, actual)
    }
}
