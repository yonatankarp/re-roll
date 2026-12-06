package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.AlreadyReplaced
import com.yonatankarp.reroll.kernel.library.Library.Finding.DeclaredTwice
import com.yonatankarp.reroll.kernel.library.Library.Finding.NotOwn
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReferenceUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacementCycle
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesAnotherKind
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnknown
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.UnknownReference
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

private const val MILL_GOBLIN = "the-mill:monster/mill-goblin"
private const val APPRENTICE = "the-mill:monster/apprentice"
private const val SACK = "the-mill:item/sack"
private const val MILLERS_WIFE = "the-mill:monster/millers-wife"
private const val MILLERS_SON = "the-mill:monster/millers-son"

// Everything in the way of a library is found at once, in the order it is looked for: what every pack declares,
// then what every entry replaces, then each entry's ring and references, then what each pack names besides.
class LibrarySeveralFindingsTest {
    // The mill has one of every finding. The expansion's spiked club replaces and refers to the club of a bestiary
    // it does not require, and in the bestiary the goblin and the wolf replace each other.
    @Test
    fun `one adventure with one of every finding has them all found in the order they are looked for`() {
        // Given
        val mill = anAdventure(
            entry("the-ford:monster/ferryman"),
            entry(MILLER),
            entry(MILLER),
            entry(APPRENTICE, replaces = NOBODY_AT_THE_MILL),
            entry(SACK, replaces = MILLER),
            entry(MILLERS_WIFE, replaces = MILLER),
            entry(MILLERS_SON, replaces = MILLER),
            entry(MILL_GOBLIN, replaces = GOBLIN, refersTo = listOf(NOBODY_AT_THE_MILL, WOLF, MILLER)),
            requires = listOf(BESTIARY, EXPANSION),
            names = listOf(NOBODY_AT_THE_MILL, GOBLIN, CLUB),
        )
        val spikedClub = entry(SPIKED_CLUB, replaces = CLUB, refersTo = listOf(CLUB))
        val expansion = anExpansion(spikedClub, requires = emptyList())
        val bestiary = aBestiary(entry(CLUB), entry(GOBLIN, replaces = WOLF), entry(WOLF, replaces = GOBLIN))
        val expected = listOf(
            NotOwn(id(THE_MILL), content("the-ford:monster/ferryman")),
            DeclaredTwice(id(THE_MILL), content(MILLER)),
            ReplacesUnrequired(id(EXPANSION), content(SPIKED_CLUB), content(CLUB)),
            ReplacesUnknown(id(THE_MILL), content(APPRENTICE), content(NOBODY_AT_THE_MILL)),
            ReplacesAnotherKind(id(THE_MILL), content(SACK)),
            AlreadyReplaced(id(THE_MILL), content(MILLERS_SON), content(MILLER), content(MILLERS_WIFE)),
            AlreadyReplaced(id(THE_MILL), content(MILL_GOBLIN), content(GOBLIN), content(WOLF)),
            ReferenceUnrequired(id(EXPANSION), content(CLUB), content(SPIKED_CLUB)),
            ReplacementCycle(id(THE_MILL), content(MILL_GOBLIN), content(MILL_GOBLIN)),
            UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), content(MILL_GOBLIN)),
            ReplacementCycle(id(THE_MILL), content(WOLF), content(MILL_GOBLIN)),
            UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), null),
            ReplacementCycle(id(THE_MILL), content(GOBLIN), null),
        )

        // When
        val actual = libraryOf(mill, expansion, bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill on the expansion on the bestiary, and each of the three declares something wrongly, replaces
    // nothing declared and refers to nothing declared.
    @Test
    fun `each step is taken for every pack in the order they load before the next step begins`() {
        // Given
        val mill = anAdventure(
            entry(MILLER, replaces = NOBODY_AT_THE_MILL, refersTo = listOf(NOBODY_AT_THE_MILL)),
            entry("bestiary:monster/rat"),
            requires = listOf(EXPANSION),
            names = listOf(NOBODY_AT_THE_MILL),
        )
        val expansion = anExpansion(
            entry(OGRE, refersTo = listOf("expansion:monster/nothing")),
            entry(GOBLIN_CHIEF, replaces = "expansion:monster/nothing"),
            entry(GOBLIN_CHIEF),
        )
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = NO_MONSTER),
            entry(GOBLIN),
            entry(WOLF, refersTo = listOf(NO_MONSTER)),
        )
        val expected = listOf(
            DeclaredTwice(id(BESTIARY), content(GOBLIN)),
            DeclaredTwice(id(EXPANSION), content(GOBLIN_CHIEF)),
            NotOwn(id(THE_MILL), content("bestiary:monster/rat")),
            ReplacesUnknown(id(BESTIARY), content(GOBLIN), content(NO_MONSTER)),
            ReplacesUnknown(id(EXPANSION), content(GOBLIN_CHIEF), content("expansion:monster/nothing")),
            ReplacesUnknown(id(THE_MILL), content(MILLER), content(NOBODY_AT_THE_MILL)),
            UnknownReference(id(BESTIARY), content(NO_MONSTER), content(WOLF)),
            UnknownReference(id(EXPANSION), content("expansion:monster/nothing"), content(OGRE)),
            UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), content(MILLER)),
            UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), null),
        )

        // When
        val actual = libraryOf(mill, expansion, bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // Wolf, club, goblin: neither the order of their ids nor its reverse.
    @Test
    fun `the entries of a pack are read in the order it lists them`() {
        // Given
        val bestiary = aBestiary(
            entry(WOLF, refersTo = listOf("bestiary:item/fang")),
            entry(CLUB, refersTo = listOf("bestiary:item/wood")),
            entry(GOBLIN, refersTo = listOf("bestiary:item/sling")),
        )
        val expected = listOf(
            UnknownReference(id(BESTIARY), content("bestiary:item/fang"), content(WOLF)),
            UnknownReference(id(BESTIARY), content("bestiary:item/wood"), content(CLUB)),
            UnknownReference(id(BESTIARY), content("bestiary:item/sling"), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the wilderness and then the bestiary, and the wilderness the bestiary. They load bestiary,
    // wilderness, mill: not as the mill lists them, and not by id.
    @Test
    fun `packs are read in the order they load`() {
        // Given
        val mill = anAdventure(requires = listOf(WILDERNESS, BESTIARY))
        val wilderness = pack(
            WILDERNESS,
            entry("wilderness:monster/bear", refersTo = listOf("wilderness:item/nothing")),
            requires = listOf(BESTIARY),
        )
        val bestiary = aBestiary(entry(GOBLIN, refersTo = listOf(NO_ITEM)))
        val expected = listOf(
            UnknownReference(id(BESTIARY), content(NO_ITEM), content(GOBLIN)),
            UnknownReference(id(WILDERNESS), content("wilderness:item/nothing"), content("wilderness:monster/bear")),
        )

        // When
        val actual = libraryOf(mill, wilderness, bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }
}
