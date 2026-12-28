package com.yonatankarp.reroll.importer.dnd

// A book made up for the tests, its library's headings as the family links read them: a family with stat blocks and
// a lair under it, a family that lists its members by name, a family inside it, a lair named for a person, a lair
// with a stat block below it, and another book's family.
fun ashfallHeadings(): List<Placed> = listOf(
    Placed("0001-bestiary.md", 1, "Bestiary"),
    Placed("0002-cinder-hounds.md", 2, "Cinder Hounds", entities = listOf("ashfall:monster-family/cinder-hounds")),
    Placed("0003-cinder-hound.md", 3, "Cinder Hound", entities = listOf("ashfall:monster/cinder-hound")),
    Placed("0004-elder-cinder-hound.md", 3, "Elder Cinder Hound", entities = listOf("ashfall:monster/elder-cinder-hound")),
    Placed("0005-cinder-hound-lair.md", 3, "Cinder Hound Lair", entities = listOf("ashfall:lair/cinder-hound-lair")),
    Placed("0006-ash-spirits.md", 2, "Ash Spirits", "Soot Wraith\n  Embers (all)  \nUnknown\nSoot Wraith\n", listOf("ashfall:monster-family/ash-spirits")),
    Placed("0007-embers.md", 2, "Embers", entities = listOf("ashfall:monster-family/embers")),
    Placed("0007-embers.md", 3, "Ember Imp", entities = listOf("ashfall:monster/ember-imp")),
    Placed("0008-the-grey-matrons-lair.md", 2, "The Grey Matron’s Lair", entities = listOf("ashfall:lair/grey-matrons-lair")),
    Placed("0009-ruins.md", 2, "Ruins", entities = listOf("ashfall:lair/ruins")),
    Placed("0009-ruins.md", 3, "Ash Crawler", entities = listOf("ashfall:monster/ash-crawler")),
    Placed("0010-borrowed.md", 2, "Borrowed Family", entities = listOf("srd52:monster-family/borrowed")),
)

// The elder hound prints in-lair numbers; the SRD's Soot Wraith is found by name; the Grey Matron is a person and a
// monster whose name leaves out "The".
fun ashfallLook(): Look = Look(
    inLair = { it == "ashfall:monster/elder-cinder-hound" },
    named = { if (it == "Soot Wraith") "srd52:monster/soot-wraith" else null },
    people = listOf("ashfall:npc/grey-matron" to "The Grey Matron", "ashfall:monster/grey-matron" to "Grey Matron"),
)
