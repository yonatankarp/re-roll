package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Each section's links to the sections of its family, members, lair and owners.
class LinksIndexTest {
    // Both ways within the book, but not within one file; one way from this book to another's, for a member found
    // elsewhere and for another book's family of this book's stat block.
    @Test
    fun `links go both ways in the book and one way to another book`() {
        // Given
        val links = LinkedHashMap(familyLinks("ashfall", ashfallHeadings(), ashfallLook()))
        links["srd52:monster-family/wraiths"] = listOf("ashfall:monster/cinder-hound")
        val elsewhere = { id: String ->
            when (id) {
                "srd52:monster/soot-wraith" -> Elsewhere("srd52", "0100-soot-wraith.md", "Soot Wraith")
                "srd52:monster-family/wraiths" -> Elsewhere("srd52", "0099-wraiths.md", "Wraiths")
                else -> null
            }
        }
        val expected = listOf(
            "0002-cinder-hounds.md" to listOf(
                LinkRef(null, "0003-cinder-hound.md", "Cinder Hound", Rel.Member),
                LinkRef(null, "0004-elder-cinder-hound.md", "Elder Cinder Hound", Rel.Member),
            ),
            "0003-cinder-hound.md" to listOf(
                LinkRef(null, "0002-cinder-hounds.md", "Cinder Hounds", Rel.Family),
                LinkRef("srd52", "0099-wraiths.md", "Wraiths", Rel.Family),
            ),
            "0004-elder-cinder-hound.md" to listOf(
                LinkRef(null, "0002-cinder-hounds.md", "Cinder Hounds", Rel.Family),
                LinkRef(null, "0005-cinder-hound-lair.md", "Cinder Hound Lair", Rel.Lair),
            ),
            "0005-cinder-hound-lair.md" to listOf(LinkRef(null, "0004-elder-cinder-hound.md", "Elder Cinder Hound", Rel.Owner)),
            "0006-ash-spirits.md" to listOf(
                LinkRef("srd52", "0100-soot-wraith.md", "Soot Wraith", Rel.Member),
                LinkRef(null, "0007-embers.md", "Embers", Rel.Member),
            ),
            "0007-embers.md" to listOf(LinkRef(null, "0006-ash-spirits.md", "Ash Spirits", Rel.Family)),
        )

        // When
        val actual = linksIndex(ashfallHeadings(), links, elsewhere).toList()

        // Then
        assertEquals(expected, actual)
    }

    // The hound's own section, not the earlier one that mentions it; the pup, with none of its own, the one that states it.
    @Test
    fun `a link leads to the section told as an entry, else to one that states it beside another`() {
        // Given
        val headings = listOf(
            Placed("0001-a.md", 2, "Hounds", entities = listOf("a:monster-family/hounds")),
            Placed("0002-b.md", 3, "Kennel Rules", entities = listOf("a:lookup/kennel", "a:monster/hound", "a:monster/pup")),
            Placed("0003-c.md", 3, "Hound", entities = listOf("a:monster/hound")),
        )
        val expected = listOf(LinkRef(null, "0003-c.md", "Hound", Rel.Member), LinkRef(null, "0002-b.md", "Kennel Rules", Rel.Member))

        // When
        val actual = linksIndex(headings, mapOf("a:monster-family/hounds" to listOf("a:monster/hound", "a:monster/pup"))).getValue("0001-a.md").toList()

        // Then
        assertEquals(expected, actual)
    }
}
