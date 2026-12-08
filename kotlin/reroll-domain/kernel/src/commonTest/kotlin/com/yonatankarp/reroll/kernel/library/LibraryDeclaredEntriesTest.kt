package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.DeclaredTwice
import com.yonatankarp.reroll.kernel.library.Library.Finding.NotOwn
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnknown
import com.yonatankarp.reroll.kernel.library.Library.Finding.UnknownReference
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryDeclaredEntriesTest {
    @Test
    fun `a pack cannot declare an entry under the id of another pack`() {
        // Given
        val bestiary = aBestiary(entry(OGRE))
        val expected = listOf(NotOwn(id(BESTIARY), content(OGRE)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry under the id of another pack is found wherever the pack lists it`() {
        // Given
        val bestiaries = mapOf(
            "first" to aBestiary(entry(OGRE), entry(GOBLIN), entry(WOLF)),
            "in the middle" to aBestiary(entry(GOBLIN), entry(OGRE), entry(WOLF)),
            "last" to aBestiary(entry(GOBLIN), entry(WOLF), entry(OGRE)),
        )
        val expected = bestiaries.mapValues { listOf(NotOwn(id(BESTIARY), content(OGRE))) }

        // When
        val actual = bestiaries.mapValues { (_, bestiary) -> libraryOf(bestiary).findings() }

        // Then
        assertEquals(expected, actual)
    }

    // The ogre is listed twice. Under another pack's id it is found each time, and is not an id declared twice.
    @Test
    fun `every entry under the id of another pack is found in the order listed`() {
        // Given
        val bestiary = aBestiary(entry(OGRE), entry("armoury:item/club"), entry(OGRE))
        val expected = listOf(
            NotOwn(id(BESTIARY), content(OGRE)),
            NotOwn(id(BESTIARY), content("armoury:item/club")),
            NotOwn(id(BESTIARY), content(OGRE)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion declares a goblin of its own under the bestiary's id. That is how to declare nothing: an entry
    // that takes the goblin's place has its own id and says what it replaces.
    @Test
    fun `a pack cannot declare an entry under the id of a pack it requires`() {
        // Given
        val expansion = anExpansion(entry(GOBLIN))
        val expected = listOf(NotOwn(id(EXPANSION), content(GOBLIN)))

        // When
        val actual = libraryOf(expansion, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the wilderness and then the bestiary, and the wilderness the bestiary. They load bestiary,
    // wilderness, mill: not as the mill lists them, and not by id.
    @Test
    fun `entries under the id of another pack are found pack by pack in the order they load`() {
        // Given
        val mill = anAdventure(entry("homebrew:monster/miller"), requires = listOf(WILDERNESS, BESTIARY))
        val wilderness = pack(WILDERNESS, entry("homebrew:monster/bear"), requires = listOf(BESTIARY))
        val bestiary = aBestiary(entry("homebrew:monster/goblin"))
        val expected = listOf(
            NotOwn(id(BESTIARY), content("homebrew:monster/goblin")),
            NotOwn(id(WILDERNESS), content("homebrew:monster/bear")),
            NotOwn(id(THE_MILL), content("homebrew:monster/miller")),
        )

        // When
        val actual = libraryOf(mill, bestiary, wilderness).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id that only starts with the name of the pack is not its own`() {
        // Given
        val bestiary = aBestiary(entry("bestiary.extra:monster/goblin"), entry("bestiary-two:monster/goblin"))
        val expected = listOf(
            NotOwn(id(BESTIARY), content("bestiary.extra:monster/goblin")),
            NotOwn(id(BESTIARY), content("bestiary-two:monster/goblin")),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The ogre replaces and refers to a monster nobody declares, which would be two more findings.
    @Test
    fun `what an entry under the id of another pack replaces and refers to is not read`() {
        // Given
        val ogre = entry(OGRE, replaces = NO_MONSTER, refersTo = listOf(NO_MONSTER))
        val expected = listOf(NotOwn(id(BESTIARY), content(OGRE)))

        // When
        val actual = libraryOf(aBestiary(ogre, entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pack cannot declare an id twice`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN), entry(GOBLIN))
        val expected = listOf(DeclaredTwice(id(BESTIARY), content(GOBLIN)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id declared twice is found wherever the pack lists the two`() {
        // Given
        val bestiaries = mapOf(
            "first and second" to aBestiary(entry(GOBLIN), entry(GOBLIN), entry(WOLF), entry(CLUB)),
            "first and last" to aBestiary(entry(GOBLIN), entry(WOLF), entry(CLUB), entry(GOBLIN)),
            "the two in the middle" to aBestiary(entry(WOLF), entry(GOBLIN), entry(GOBLIN), entry(CLUB)),
        )
        val expected = bestiaries.mapValues { listOf(DeclaredTwice(id(BESTIARY), content(GOBLIN))) }

        // When
        val actual = bestiaries.mapValues { (_, bestiary) -> libraryOf(bestiary).findings() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id declared three times is found twice`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN), entry(GOBLIN), entry(WOLF), entry(GOBLIN))
        val expected = listOf(
            DeclaredTwice(id(BESTIARY), content(GOBLIN)),
            DeclaredTwice(id(BESTIARY), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // Goblin, wolf, wolf, goblin: the second wolf is met before the second goblin.
    @Test
    fun `ids declared twice are found in the order their second copies are listed`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN), entry(WOLF), entry(WOLF), entry(GOBLIN))
        val expected = listOf(DeclaredTwice(id(BESTIARY), content(WOLF)), DeclaredTwice(id(BESTIARY), content(GOBLIN)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the wilderness, which loads first though its id comes last.
    @Test
    fun `ids declared twice are found pack by pack in the order they load`() {
        // Given
        val mill = anAdventure(entry(MILLER), entry(MILLER), requires = listOf(WILDERNESS))
        val wilderness = pack(WILDERNESS, entry("wilderness:monster/bear"), entry("wilderness:monster/bear"))
        val expected = listOf(
            DeclaredTwice(id(WILDERNESS), content("wilderness:monster/bear")),
            DeclaredTwice(id(THE_MILL), content(MILLER)),
        )

        // When
        val actual = libraryOf(mill, wilderness).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The second goblin replaces and refers to a monster nobody declares, which would be two more findings.
    @Test
    fun `what the second copy of an id replaces and refers to is not read`() {
        // Given
        val again = entry(GOBLIN, replaces = NO_MONSTER, refersTo = listOf(NO_MONSTER))
        val expected = listOf(DeclaredTwice(id(BESTIARY), content(GOBLIN)))

        // When
        val actual = libraryOf(aBestiary(entry(GOBLIN), again)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first copy of an id declared twice is the one that counts`() {
        // Given
        val first = entry(GOBLIN, replaces = NO_MONSTER, refersTo = listOf(NO_MONSTER))
        val expected = listOf(
            DeclaredTwice(id(BESTIARY), content(GOBLIN)),
            ReplacesUnknown(id(BESTIARY), content(GOBLIN), content(NO_MONSTER)),
            UnknownReference(id(BESTIARY), content(NO_MONSTER), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(aBestiary(first, entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry is held to its own packs id before it is held to be declared once`() {
        // Given
        val bestiary = aBestiary(entry(OGRE), entry(OGRE), entry(GOBLIN), entry(GOBLIN))
        val expected = listOf(
            NotOwn(id(BESTIARY), content(OGRE)),
            NotOwn(id(BESTIARY), content(OGRE)),
            DeclaredTwice(id(BESTIARY), content(GOBLIN)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }
}
