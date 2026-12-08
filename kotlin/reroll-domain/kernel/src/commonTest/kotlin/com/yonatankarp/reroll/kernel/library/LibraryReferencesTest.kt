package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.ReferenceUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnknown
import com.yonatankarp.reroll.kernel.library.Library.Finding.UnknownReference
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

private const val ARMOURYS_CLUB = "armoury:item/club"
private const val AXE = "armoury:item/axe"
private const val BOW = "armoury:item/bow"

// What an entry may refer to: an entry that is declared, by a pack its own requires.
class LibraryReferencesTest {
    @Test
    fun `an entry may refer to entries of its own pack and of a pack it requires and to itself`() {
        // Given
        val chief = entry(GOBLIN_CHIEF, refersTo = listOf(GOBLIN, OGRE, GOBLIN_CHIEF))
        val ogre = entry(OGRE)
        val goblin = entry(GOBLIN)
        val expected = mapOf(GOBLIN_CHIEF to chief, GOBLIN to goblin, OGRE to ogre)

        // When
        val actual = libraryOf(anExpansion(chief, ogre), aBestiary(goblin)).playing(GOBLIN_CHIEF, GOBLIN, OGRE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry cannot refer to one that nobody declares`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, refersTo = listOf(NO_ITEM)))
        val expected = listOf(UnknownReference(id(BESTIARY), content(NO_ITEM), content(GOBLIN)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reference to nothing declared is found wherever the entry writes it`() {
        // Given
        val carried = mapOf(
            "first" to listOf(NO_ITEM, CLUB, WOLF),
            "in the middle" to listOf(CLUB, NO_ITEM, WOLF),
            "last" to listOf(CLUB, WOLF, NO_ITEM),
        )
        val expected = carried.mapValues { listOf(UnknownReference(id(BESTIARY), content(NO_ITEM), content(GOBLIN))) }

        // When
        val actual = carried.mapValues { (_, references) ->
            libraryOf(aBestiary(entry(GOBLIN, refersTo = references), entry(CLUB), entry(WOLF))).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every reference to nothing declared is found as often and in the order written`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, refersTo = listOf(NO_ITEM, "armoury:item/nothing", NO_ITEM)))
        val expected = listOf(
            UnknownReference(id(BESTIARY), content(NO_ITEM), content(GOBLIN)),
            UnknownReference(id(BESTIARY), content("armoury:item/nothing"), content(GOBLIN)),
            UnknownReference(id(BESTIARY), content(NO_ITEM), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // Of the bestiary's five monsters the first, the third and the last carry an item nobody declares.
    @Test
    fun `references to nothing declared are found under the first a middle and the last entry`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, refersTo = listOf("bestiary:item/axe")),
            entry(WOLF),
            entry(WOLF_RIDER, refersTo = listOf("bestiary:item/bow")),
            entry(BEAR),
            entry("bestiary:monster/hunter", refersTo = listOf("bestiary:item/spear")),
        )
        val expected = listOf(
            UnknownReference(id(BESTIARY), content("bestiary:item/axe"), content(GOBLIN)),
            UnknownReference(id(BESTIARY), content("bestiary:item/bow"), content(WOLF_RIDER)),
            UnknownReference(id(BESTIARY), content("bestiary:item/spear"), content("bestiary:monster/hunter")),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The armoury and its club are installed. The run is of the bestiary alone.
    @Test
    fun `an entry cannot refer to one of a pack left out of the run`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, refersTo = listOf(ARMOURYS_CLUB)))
        val armoury = pack(ARMOURY, entry(ARMOURYS_CLUB))
        val expected = listOf(UnknownReference(id(BESTIARY), content(ARMOURYS_CLUB), content(GOBLIN)))

        // When
        val actual = libraryOf(bestiary, armoury).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the armoury and the bestiary, so both load. The bestiary itself requires nothing.
    @Test
    fun `an entry cannot refer to one of a pack its own does not require`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, refersTo = listOf(ARMOURYS_CLUB)))
        val armoury = pack(ARMOURY, entry(ARMOURYS_CLUB))
        val mill = anAdventure(requires = listOf(ARMOURY, BESTIARY))
        val expected = listOf(ReferenceUnrequired(id(BESTIARY), content(ARMOURYS_CLUB), content(GOBLIN)))

        // When
        val actual = libraryOf(mill, bestiary, armoury).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin refers to the armoury's club, itself, the axe, itself and the bow.
    @Test
    fun `references to a pack not required are found first in the middle and last`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, refersTo = listOf(ARMOURYS_CLUB, GOBLIN, AXE, GOBLIN, BOW)))
        val armoury = pack(ARMOURY, entry(ARMOURYS_CLUB), entry(AXE), entry(BOW))
        val mill = anAdventure(requires = listOf(ARMOURY, BESTIARY))
        val expected = listOf(
            ReferenceUnrequired(id(BESTIARY), content(ARMOURYS_CLUB), content(GOBLIN)),
            ReferenceUnrequired(id(BESTIARY), content(AXE), content(GOBLIN)),
            ReferenceUnrequired(id(BESTIARY), content(BOW), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(mill, bestiary, armoury).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `references of both wrong kinds are found in the order the entry writes them`() {
        // Given
        val goblin = entry(GOBLIN, refersTo = listOf(ARMOURYS_CLUB, NO_ITEM, AXE, "armoury:item/nothing"))
        val armoury = pack(ARMOURY, entry(ARMOURYS_CLUB), entry(AXE))
        val mill = anAdventure(requires = listOf(ARMOURY, BESTIARY))
        val expected = listOf(
            ReferenceUnrequired(id(BESTIARY), content(ARMOURYS_CLUB), content(GOBLIN)),
            UnknownReference(id(BESTIARY), content(NO_ITEM), content(GOBLIN)),
            ReferenceUnrequired(id(BESTIARY), content(AXE), content(GOBLIN)),
            UnknownReference(id(BESTIARY), content("armoury:item/nothing"), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(mill, aBestiary(goblin), armoury).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The homebrew requires nothing. Its wolf rider refers to the goblin, for which the expansion's chief plays:
    // what counts is the bestiary, the pack of the id the rider wrote.
    @Test
    fun `a reference to a replaced entry is held to the pack of the id as written`() {
        // Given
        val homebrew = pack(HOMEBREW, entry("homebrew:monster/wolf-rider", refersTo = listOf(GOBLIN)))
        val expansion = anExpansion(entry(GOBLIN_CHIEF, replaces = GOBLIN))
        val mill = anAdventure(requires = listOf(BESTIARY, HOMEBREW, EXPANSION))
        val expected = listOf(
            ReferenceUnrequired(id(HOMEBREW), content(GOBLIN), content("homebrew:monster/wolf-rider")),
        )

        // When
        val actual = libraryOf(mill, homebrew, expansion, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin replaces nothing declared, so it replaced nothing and plays, and what it carries is looked for.
    @Test
    fun `what an entry refers to is read though its replacement was refused`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = NO_MONSTER, refersTo = listOf(NO_ITEM)))
        val expected = listOf(
            ReplacesUnknown(id(BESTIARY), content(GOBLIN), content(NO_MONSTER)),
            UnknownReference(id(BESTIARY), content(NO_ITEM), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin carries an item nobody declares and is replaced by the chief, whose crown nobody declares either.
    // Only the chief plays, so only the crown is looked for.
    @Test
    fun `what a replaced entry refers to is not read though its replacement has findings of its own`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, refersTo = listOf(NO_ITEM)),
            entry("bestiary:monster/goblin-chief", replaces = GOBLIN, refersTo = listOf("bestiary:item/crown")),
        )
        val expected = listOf(
            UnknownReference(id(BESTIARY), content("bestiary:item/crown"), content("bestiary:monster/goblin-chief")),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }
}
