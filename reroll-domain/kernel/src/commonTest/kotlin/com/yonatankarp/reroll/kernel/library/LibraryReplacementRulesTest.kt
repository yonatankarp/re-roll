package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.AlreadyReplaced
import com.yonatankarp.reroll.kernel.library.Library.Finding.NotOwn
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesAnotherKind
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnknown
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnrequired
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

private const val GOBLIN_KING = "bestiary:monster/goblin-king"
private const val BESTIARYS_CHIEF = "bestiary:monster/goblin-chief"
private const val TROLL = "expansion:monster/troll"
private const val HOMEBREWS_KING = "homebrew:monster/goblin-king"

// What an entry may replace: an entry that is declared, by a pack its own requires, of its own kind, that nobody
// replaced before. The four are asked in that order, entry by entry as the packs load.
class LibraryReplacementRulesTest {
    @Test
    fun `an entry cannot replace one that nobody declares`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = NO_MONSTER))
        val expected = listOf(ReplacesUnknown(id(BESTIARY), content(GOBLIN), content(NO_MONSTER)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that replaces nothing declared is found wherever the pack lists it`() {
        // Given
        val bestiaries = mapOf(
            GOBLIN to aBestiary(entry(GOBLIN, replaces = NO_MONSTER), entry(WOLF), entry(BEAR)),
            WOLF to aBestiary(entry(GOBLIN), entry(WOLF, replaces = NO_MONSTER), entry(BEAR)),
            BEAR to aBestiary(entry(GOBLIN), entry(WOLF), entry(BEAR, replaces = NO_MONSTER)),
        )
        val expected = bestiaries.mapValues { (replacing, _) ->
            listOf(ReplacesUnknown(id(BESTIARY), content(replacing), content(NO_MONSTER)))
        }

        // When
        val actual = bestiaries.mapValues { (_, bestiary) -> libraryOf(bestiary).findings() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every entry that replaces nothing declared is found in the order listed`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = NO_MONSTER),
            entry(WOLF, replaces = "expansion:monster/nothing"),
            entry(BEAR, replaces = NO_MONSTER),
        )
        val expected = listOf(
            ReplacesUnknown(id(BESTIARY), content(GOBLIN), content(NO_MONSTER)),
            ReplacesUnknown(id(BESTIARY), content(WOLF), content("expansion:monster/nothing")),
            ReplacesUnknown(id(BESTIARY), content(BEAR), content(NO_MONSTER)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion and its ogre are installed. The run is of the bestiary alone.
    @Test
    fun `an entry cannot replace one of a pack left out of the run`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = OGRE))
        val expansion = anExpansion(entry(OGRE), requires = emptyList())
        val expected = listOf(ReplacesUnknown(id(BESTIARY), content(GOBLIN), content(OGRE)))

        // When
        val actual = libraryOf(bestiary, expansion).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry declared under the id of another pack is not there to replace`() {
        // Given
        val bestiary = aBestiary(entry(OGRE), entry(GOBLIN, replaces = OGRE))
        val expected = listOf(
            NotOwn(id(BESTIARY), content(OGRE)),
            ReplacesUnknown(id(BESTIARY), content(GOBLIN), content(OGRE)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary and the expansion, so both load. The expansion itself requires nothing.
    @Test
    fun `an entry cannot replace one of a pack its own does not require`() {
        // Given
        val expansion = anExpansion(entry(GOBLIN_CHIEF, replaces = GOBLIN), requires = emptyList())
        val mill = anAdventure(requires = listOf(BESTIARY, EXPANSION))
        val expected = listOf(ReplacesUnrequired(id(EXPANSION), content(GOBLIN_CHIEF), content(GOBLIN)))

        // When
        val actual = libraryOf(mill, expansion, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry cannot replace one of a pack that requires its own`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = OGRE))
        val expected = listOf(ReplacesUnrequired(id(BESTIARY), content(GOBLIN), content(OGRE)))

        // When
        val actual = libraryOf(anExpansion(entry(OGRE)), bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // Of the expansion's five entries the first, the third and the last replace one of the bestiary's.
    @Test
    fun `entries that replace one of a pack not required are found first in the middle and last`() {
        // Given
        val expansion = anExpansion(
            entry(GOBLIN_CHIEF, replaces = GOBLIN),
            entry(OGRE),
            entry("expansion:monster/dire-wolf", replaces = WOLF),
            entry(TROLL),
            entry("expansion:monster/cave-bear", replaces = BEAR),
            requires = emptyList(),
        )
        val mill = anAdventure(requires = listOf(BESTIARY, EXPANSION))
        val expected = listOf(
            ReplacesUnrequired(id(EXPANSION), content(GOBLIN_CHIEF), content(GOBLIN)),
            ReplacesUnrequired(id(EXPANSION), content("expansion:monster/dire-wolf"), content(WOLF)),
            ReplacesUnrequired(id(EXPANSION), content("expansion:monster/cave-bear"), content(BEAR)),
        )

        // When
        val actual = libraryOf(mill, expansion, aBestiary(entry(GOBLIN), entry(WOLF), entry(BEAR))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item cannot replace a monster`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN), entry(CLUB, replaces = GOBLIN))
        val expected = listOf(ReplacesAnotherKind(id(BESTIARY), content(CLUB)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The club, an item, replaces the goblin, and the bear, a monster, replaces the club.
    @Test
    fun `entries that replace one of another kind are found first and last`() {
        // Given
        val bestiary = aBestiary(
            entry(CLUB, replaces = GOBLIN),
            entry(GOBLIN),
            entry(WOLF),
            entry(BEAR, replaces = CLUB),
        )
        val expected = listOf(
            ReplacesAnotherKind(id(BESTIARY), content(CLUB)),
            ReplacesAnotherKind(id(BESTIARY), content(BEAR)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion's spiked club would replace the bestiary's goblin: another kind, of a pack it does not require.
    @Test
    fun `a replacement is held to what its pack requires before it is held to its kind`() {
        // Given
        val expansion = anExpansion(entry(SPIKED_CLUB, replaces = GOBLIN), requires = emptyList())
        val mill = anAdventure(requires = listOf(BESTIARY, EXPANSION))
        val expected = listOf(ReplacesUnrequired(id(EXPANSION), content(SPIKED_CLUB), content(GOBLIN)))

        // When
        val actual = libraryOf(mill, expansion, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry cannot replace one that another replaced before it`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN),
            entry(BESTIARYS_CHIEF, replaces = GOBLIN),
            entry(GOBLIN_KING, replaces = GOBLIN),
        )
        val expected = listOf(
            AlreadyReplaced(id(BESTIARY), content(GOBLIN_KING), content(GOBLIN), content(BESTIARYS_CHIEF)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion and the homebrew each replace the goblin. The mill requires the homebrew first, and the
    // expansion still loads before it.
    @Test
    fun `of two packs that replace one entry the one that loads first holds it`() {
        // Given
        val homebrew = pack(HOMEBREW, entry(HOMEBREWS_KING, replaces = GOBLIN), requires = listOf(BESTIARY))
        val expansion = anExpansion(entry(GOBLIN_CHIEF, replaces = GOBLIN))
        val mill = anAdventure(requires = listOf(HOMEBREW, EXPANSION))
        val expected = listOf(
            AlreadyReplaced(id(HOMEBREW), content(HOMEBREWS_KING), content(GOBLIN), content(GOBLIN_CHIEF)),
        )

        // When
        val actual = libraryOf(mill, homebrew, expansion, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every later entry that replaces a replaced one is told who was first`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN),
            entry(BESTIARYS_CHIEF, replaces = GOBLIN),
            entry(GOBLIN_KING, replaces = GOBLIN),
            entry("bestiary:monster/goblin-emperor", replaces = GOBLIN),
        )
        val expected = listOf(
            AlreadyReplaced(id(BESTIARY), content(GOBLIN_KING), content(GOBLIN), content(BESTIARYS_CHIEF)),
            AlreadyReplaced(
                id(BESTIARY),
                content("bestiary:monster/goblin-emperor"),
                content(GOBLIN),
                content(BESTIARYS_CHIEF),
            ),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The chief replaced the goblin, and then the club would: another kind, of an entry already replaced.
    @Test
    fun `a replacement is held to its kind before it is held to be the first`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN),
            entry(BESTIARYS_CHIEF, replaces = GOBLIN),
            entry(CLUB, replaces = GOBLIN),
        )
        val expected = listOf(ReplacesAnotherKind(id(BESTIARY), content(CLUB)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The club comes first and may not replace the goblin, so the chief after it is the first that does.
    @Test
    fun `an entry whose replacement was refused does not hold what it would have replaced`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN),
            entry(CLUB, replaces = GOBLIN),
            entry(BESTIARYS_CHIEF, replaces = GOBLIN),
            entry(GOBLIN_KING, replaces = GOBLIN),
        )
        val expected = listOf(
            ReplacesAnotherKind(id(BESTIARY), content(CLUB)),
            AlreadyReplaced(id(BESTIARY), content(GOBLIN_KING), content(GOBLIN), content(BESTIARYS_CHIEF)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion requires nothing. Its ogre replaces nothing declared, its chief the goblin of a pack not
    // required, its spiked club a troll, and two more trolls the same troll.
    @Test
    fun `replacements that are refused are found entry by entry in the order declared`() {
        // Given
        val expansion = anExpansion(
            entry(OGRE, replaces = "expansion:monster/nothing"),
            entry(GOBLIN_CHIEF, replaces = GOBLIN),
            entry(SPIKED_CLUB, replaces = TROLL),
            entry(TROLL),
            entry("expansion:monster/cave-troll", replaces = TROLL),
            entry("expansion:monster/war-troll", replaces = TROLL),
            requires = emptyList(),
        )
        val mill = anAdventure(requires = listOf(BESTIARY, EXPANSION))
        val expected = listOf(
            ReplacesUnknown(id(EXPANSION), content(OGRE), content("expansion:monster/nothing")),
            ReplacesUnrequired(id(EXPANSION), content(GOBLIN_CHIEF), content(GOBLIN)),
            ReplacesAnotherKind(id(EXPANSION), content(SPIKED_CLUB)),
            AlreadyReplaced(
                id(EXPANSION),
                content("expansion:monster/war-troll"),
                content(TROLL),
                content("expansion:monster/cave-troll"),
            ),
        )

        // When
        val actual = libraryOf(mill, expansion, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }
}
