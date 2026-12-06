package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.ReferenceUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.UnknownReference
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

private const val NOBODY_AT_THE_FORD = "the-ford:monster/nobody"

// What a pack names outside its entries, as an adventure names who is met in it, is held to the rules a reference
// of an entry is, and found under no entry.
class LibraryAdventureNamesTest {
    @Test
    fun `an adventure may name its own entries and those of a pack it requires as often as it likes`() {
        // Given
        val miller = entry(MILLER)
        val goblin = entry(GOBLIN)
        val mill = anAdventure(miller, requires = listOf(BESTIARY), names = listOf(GOBLIN, MILLER, GOBLIN))
        val expected = mapOf(MILLER to miller, GOBLIN to goblin)

        // When
        val actual = libraryOf(mill, aBestiary(goblin)).playing(MILLER, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure cannot name an entry that nobody declares`() {
        // Given
        val mill = anAdventure(names = listOf(NOBODY_AT_THE_MILL))
        val expected = listOf(UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), null))

        // When
        val actual = libraryOf(mill).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name for nothing declared is found wherever the adventure lists it`() {
        // Given
        val named = mapOf(
            "first" to listOf(NO_MONSTER, GOBLIN, WOLF),
            "in the middle" to listOf(GOBLIN, NO_MONSTER, WOLF),
            "last" to listOf(GOBLIN, WOLF, NO_MONSTER),
        )
        val expected = named.mapValues { listOf(UnknownReference(id(THE_MILL), content(NO_MONSTER), null)) }

        // When
        val actual = named.mapValues { (_, names) ->
            libraryOf(anAdventure(requires = listOf(BESTIARY), names = names), aBestiary(entry(GOBLIN), entry(WOLF)))
                .findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every name for nothing declared is found as often and in the order listed`() {
        // Given
        val mill = anAdventure(names = listOf(NOBODY_AT_THE_MILL, "the-ford:item/nothing", NOBODY_AT_THE_MILL))
        val expected = listOf(
            UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), null),
            UnknownReference(id(THE_MILL), content("the-ford:item/nothing"), null),
            UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), null),
        )

        // When
        val actual = libraryOf(mill).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The bestiary is installed, and the mill does not require it, so it does not load.
    @Test
    fun `an adventure cannot name an entry of a pack left out of the run`() {
        // Given
        val mill = anAdventure(names = listOf(GOBLIN))
        val expected = listOf(UnknownReference(id(THE_MILL), content(GOBLIN), null))

        // When
        val actual = libraryOf(mill, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that names a replaced entry meets the one that replaced it`() {
        // Given
        val chief = entry(GOBLIN_CHIEF, replaces = GOBLIN)
        val mill = anAdventure(requires = listOf(EXPANSION), names = listOf(GOBLIN))
        val expected = mapOf(GOBLIN to chief, GOBLIN_CHIEF to chief)

        // When
        val actual = libraryOf(mill, anExpansion(chief), aBestiary(entry(GOBLIN))).playing(GOBLIN, GOBLIN_CHIEF)

        // Then
        assertEquals(expected, actual)
    }

    // The ford requires the mill, so the mill loads first though its id comes last.
    @Test
    fun `what adventures name is found pack by pack in the order they load`() {
        // Given
        val mill = anAdventure(names = listOf(NOBODY_AT_THE_MILL))
        val ford = pack(THE_FORD, requires = listOf(THE_MILL), names = listOf(NOBODY_AT_THE_FORD))
        val expected = listOf(
            UnknownReference(id(THE_MILL), content(NOBODY_AT_THE_MILL), null),
            UnknownReference(id(THE_FORD), content(NOBODY_AT_THE_FORD), null),
        )

        // When
        val actual = libraryOf(ford, mill).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary and the ford, and both name the goblin. The ford requires nothing.
    @Test
    fun `what a required adventure names is held to what that adventure requires`() {
        // Given
        val mill = anAdventure(requires = listOf(BESTIARY, THE_FORD), names = listOf(GOBLIN))
        val ford = pack(THE_FORD, names = listOf(GOBLIN))
        val expected = listOf(ReferenceUnrequired(id(THE_FORD), content(GOBLIN), null))

        // When
        val actual = libraryOf(mill, ford, aBestiary(entry(GOBLIN))).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The ford is installed and names somebody nobody declares. A run of the mill does not load it.
    @Test
    fun `what an adventure left out of the run names is not read`() {
        // Given
        val ford = pack(THE_FORD, names = listOf(NOBODY_AT_THE_FORD))
        val expected = mapOf<String, Entry?>(NOBODY_AT_THE_FORD to null)

        // When
        val actual = libraryOf(anAdventure(), ford).playing(NOBODY_AT_THE_FORD)

        // Then
        assertEquals(expected, actual)
    }
}
