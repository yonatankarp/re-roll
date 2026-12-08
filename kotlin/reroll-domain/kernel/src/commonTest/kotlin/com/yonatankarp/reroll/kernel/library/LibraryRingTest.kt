package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.AlreadyReplaced
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReferenceUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacementCycle
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.UnknownReference
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

// Entries that replace each other in a ring: none of them plays. A ring that nothing leads into is let be, and one
// that something refers to, names or would replace is found there.
class LibraryRingTest {
    @Test
    fun `an entry that replaces itself plays under no id and is in nobodys way`() {
        // Given
        val wolf = entry(WOLF)
        val bestiary = aBestiary(entry(GOBLIN, replaces = GOBLIN), wolf)
        val expected = mapOf(GOBLIN to null, WOLF to wolf)

        // When
        val actual = libraryOf(bestiary).playing(GOBLIN, WOLF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two entries that replace each other play under no id and are in nobodys way`() {
        // Given
        val club = entry(CLUB)
        val bestiary = aBestiary(entry(GOBLIN, replaces = WOLF), entry(WOLF, replaces = GOBLIN), club)
        val expected = mapOf(GOBLIN to null, WOLF to null, CLUB to club)

        // When
        val actual = libraryOf(bestiary).playing(GOBLIN, WOLF, CLUB)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring of three that nothing leads into plays under no id`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = BEAR),
            entry(BEAR, replaces = GOBLIN),
        )
        val expected = mapOf<String, Entry?>(GOBLIN to null, WOLF to null, BEAR to null)

        // When
        val actual = libraryOf(bestiary).playing(GOBLIN, WOLF, BEAR)

        // Then
        assertEquals(expected, actual)
    }

    // The goblin and the wolf each carry an item nobody declares. Each is replaced, by the other, so nobody looks.
    @Test
    fun `what the entries of a ring refer to is not held to anything`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF, refersTo = listOf(NO_ITEM)),
            entry(WOLF, replaces = GOBLIN, refersTo = listOf(NO_ITEM)),
        )
        val expected = mapOf<String, Entry?>(GOBLIN to null, WOLF to null, NO_ITEM to null)

        // When
        val actual = libraryOf(bestiary).playing(GOBLIN, WOLF, NO_ITEM)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry cannot refer to one of two that replace each other`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = GOBLIN),
            entry(WOLF_RIDER, refersTo = listOf(GOBLIN)),
        )
        val expected = listOf(ReplacementCycle(id(BESTIARY), content(GOBLIN), content(WOLF_RIDER)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring is found once for each reference into it in the order they are written`() {
        // Given
        val bestiary = aBestiary(
            entry(WOLF_RIDER, refersTo = listOf(WOLF, GOBLIN)),
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = GOBLIN),
        )
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF_RIDER)),
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(WOLF_RIDER)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry cannot refer to one that replaces itself`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = GOBLIN), entry(WOLF_RIDER, refersTo = listOf(GOBLIN)))
        val expected = listOf(ReplacementCycle(id(BESTIARY), content(GOBLIN), content(WOLF_RIDER)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin replaces the wolf, the wolf the bear, the bear the goblin. The hunter's first reference is into
    // the ring, the trapper's middle one and the tamer's last, each to another of the three.
    @Test
    fun `a ring of three is found through any of its entries wherever the reference is written`() {
        // Given
        val bestiary = aBestiary(
            entry("bestiary:monster/hunter", refersTo = listOf(GOBLIN, CLUB, CLUB)),
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = BEAR),
            entry(BEAR, replaces = GOBLIN),
            entry(CLUB),
            entry("bestiary:monster/trapper", refersTo = listOf(CLUB, WOLF, CLUB)),
            entry("bestiary:monster/tamer", refersTo = listOf(CLUB, CLUB, BEAR)),
        )
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content("bestiary:monster/hunter")),
            ReplacementCycle(id(BESTIARY), content(WOLF), content("bestiary:monster/trapper")),
            ReplacementCycle(id(BESTIARY), content(BEAR), content("bestiary:monster/tamer")),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion does not require the bestiary. Its ogre refers to the goblin, which is in a ring, and to the
    // club, which is not: the ring is what is wrong with the first, and the missing requirement with the second.
    @Test
    fun `a reference into a ring is a ring before it is a reference to a pack not required`() {
        // Given
        val expansion = anExpansion(entry(OGRE, refersTo = listOf(GOBLIN, CLUB)), requires = emptyList())
        val bestiary = aBestiary(entry(GOBLIN, replaces = WOLF), entry(WOLF, replaces = GOBLIN), entry(CLUB))
        val mill = anAdventure(requires = listOf(BESTIARY, EXPANSION))
        val expected = listOf(
            ReplacementCycle(id(EXPANSION), content(GOBLIN), content(OGRE)),
            ReferenceUnrequired(id(EXPANSION), content(CLUB), content(OGRE)),
        )

        // When
        val actual = libraryOf(mill, expansion, bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The wolf rider would replace the wolf, which the goblin replaced first, in a ring with it. The ring is found
    // under the rider itself, before what the rider refers to: nothing, the goblin of the ring, and the club.
    @Test
    fun `an entry that would replace one of a ring is found to lead into it before its references are read`() {
        // Given
        val rider = entry(WOLF_RIDER, replaces = WOLF, refersTo = listOf(NO_ITEM, GOBLIN, CLUB))
        val bestiary = aBestiary(entry(GOBLIN, replaces = WOLF), entry(WOLF, replaces = GOBLIN), rider, entry(CLUB))
        val expected = listOf(
            AlreadyReplaced(id(BESTIARY), content(WOLF_RIDER), content(WOLF), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF_RIDER), content(WOLF_RIDER)),
            UnknownReference(id(BESTIARY), content(NO_ITEM), content(WOLF_RIDER)),
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(WOLF_RIDER)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin replaces itself, and so was replaced, by itself, before the wolf rider asks.
    @Test
    fun `an entry that would replace one that replaces itself is found to lead into a ring`() {
        // Given
        val rider = entry(WOLF_RIDER, replaces = GOBLIN, refersTo = listOf(GOBLIN))
        val bestiary = aBestiary(entry(GOBLIN, replaces = GOBLIN), rider)
        val expected = listOf(
            AlreadyReplaced(id(BESTIARY), content(WOLF_RIDER), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF_RIDER), content(WOLF_RIDER)),
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(WOLF_RIDER)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion's chief replaces the goblin, and the bestiary's goblin would replace the chief. The bestiary
    // does not require the expansion, so its half never holds, and the homebrew's rider may refer to both.
    @Test
    fun `entries of two packs make no ring when the lower pack does not require the upper`() {
        // Given
        val homebrew = pack(
            HOMEBREW,
            entry("homebrew:monster/wolf-rider", refersTo = listOf(GOBLIN_CHIEF, GOBLIN)),
            requires = listOf(EXPANSION),
        )
        val expansion = anExpansion(entry(GOBLIN_CHIEF, replaces = GOBLIN))
        val bestiary = aBestiary(entry(GOBLIN, replaces = GOBLIN_CHIEF))
        val expected = listOf(ReplacesUnrequired(id(BESTIARY), content(GOBLIN), content(GOBLIN_CHIEF)))

        // When
        val actual = libraryOf(anAdventure(requires = listOf(HOMEBREW)), homebrew, expansion, bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill sends the club, the goblin, the club again and the wolf to fight. The goblin and the wolf replace
    // each other.
    @Test
    fun `an adventure cannot name an entry of a ring`() {
        // Given
        val mill = anAdventure(requires = listOf(BESTIARY), names = listOf(CLUB, GOBLIN, CLUB, WOLF))
        val bestiary = aBestiary(entry(GOBLIN, replaces = WOLF), entry(WOLF, replaces = GOBLIN), entry(CLUB))
        val expected = listOf(
            ReplacementCycle(id(THE_MILL), content(GOBLIN), null),
            ReplacementCycle(id(THE_MILL), content(WOLF), null),
        )

        // When
        val actual = libraryOf(mill, bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }
}
