package com.yonatankarp.reroll.kernel.library

import kotlin.test.Test
import kotlin.test.assertEquals

private const val GOBLIN_KING = "bestiary:monster/goblin-king"
private const val BESTIARYS_CHIEF = "bestiary:monster/goblin-chief"

class LibraryReplacementTest {
    // The wolf rider refers to the goblin, and gets the chief.
    @Test
    fun `an entry that replaces another plays under both ids`() {
        // Given
        val chief = entry(GOBLIN_CHIEF, replaces = GOBLIN)
        val rider = entry(WOLF_RIDER, refersTo = listOf(GOBLIN))
        val expected = mapOf(GOBLIN_CHIEF to chief, GOBLIN to chief, WOLF_RIDER to rider)

        // When
        val actual = libraryOf(anExpansion(chief), aBestiary(entry(GOBLIN), rider))
            .playing(GOBLIN_CHIEF, GOBLIN, WOLF_RIDER)

        // Then
        assertEquals(expected, actual)
    }

    // The homebrew's king replaces the expansion's chief, which replaces the bestiary's goblin.
    @Test
    fun `the last of a chain of replacements plays under every id of the chain`() {
        // Given
        val king = entry("homebrew:monster/goblin-king", replaces = GOBLIN_CHIEF)
        val homebrew = pack(HOMEBREW, king, requires = listOf(EXPANSION))
        val expansion = anExpansion(entry(GOBLIN_CHIEF, replaces = GOBLIN))
        val expected = mapOf("homebrew:monster/goblin-king" to king, GOBLIN_CHIEF to king, GOBLIN to king)

        // When
        val actual = libraryOf(homebrew, expansion, aBestiary(entry(GOBLIN)))
            .playing("homebrew:monster/goblin-king", GOBLIN_CHIEF, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    // One pack lists the king, then the chief the king replaces, then the goblin the chief replaces.
    @Test
    fun `an entry may replace one its own pack declares after it`() {
        // Given
        val king = entry(GOBLIN_KING, replaces = BESTIARYS_CHIEF)
        val bestiary = aBestiary(king, entry(BESTIARYS_CHIEF, replaces = GOBLIN), entry(GOBLIN))
        val expected = mapOf(GOBLIN_KING to king, BESTIARYS_CHIEF to king, GOBLIN to king)

        // When
        val actual = libraryOf(bestiary).playing(GOBLIN_KING, BESTIARYS_CHIEF, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pack may replace several entries each of its own kind`() {
        // Given
        val chief = entry(GOBLIN_CHIEF, replaces = GOBLIN)
        val spikedClub = entry(SPIKED_CLUB, replaces = CLUB)
        val expected = mapOf(GOBLIN_CHIEF to chief, GOBLIN to chief, SPIKED_CLUB to spikedClub, CLUB to spikedClub)

        // When
        val actual = libraryOf(anExpansion(chief, spikedClub), aBestiary(entry(GOBLIN), entry(CLUB)))
            .playing(GOBLIN_CHIEF, GOBLIN, SPIKED_CLUB, CLUB)

        // Then
        assertEquals(expected, actual)
    }

    // The goblin carries two items nobody declares. The chief plays in its place, so nobody looks.
    @Test
    fun `what a replaced entry refers to is not held to anything`() {
        // Given
        val goblin = entry(GOBLIN, refersTo = listOf(NO_ITEM, "armoury:item/nothing"))
        val chief = entry(GOBLIN_CHIEF, replaces = GOBLIN)
        val expected = mapOf(GOBLIN_CHIEF to chief, GOBLIN to chief, NO_ITEM to null, "armoury:item/nothing" to null)

        // When
        val actual = libraryOf(anExpansion(chief), aBestiary(goblin))
            .playing(GOBLIN_CHIEF, GOBLIN, NO_ITEM, "armoury:item/nothing")

        // Then
        assertEquals(expected, actual)
    }

    // The homebrew's wolf rider refers to the goblin and requires the bestiary, not the expansion whose chief plays
    // for it. It is held to the pack of the id it wrote.
    @Test
    fun `a pack may refer to an entry that a pack it does not require replaced`() {
        // Given
        val rider = entry("homebrew:monster/wolf-rider", refersTo = listOf(GOBLIN))
        val chief = entry(GOBLIN_CHIEF, replaces = GOBLIN)
        val homebrew = pack(HOMEBREW, rider, requires = listOf(BESTIARY))
        val mill = anAdventure(requires = listOf(EXPANSION, HOMEBREW))
        val expected = mapOf("homebrew:monster/wolf-rider" to rider, GOBLIN to chief, GOBLIN_CHIEF to chief)

        // When
        val actual = libraryOf(mill, homebrew, anExpansion(chief), aBestiary(entry(GOBLIN)))
            .playing("homebrew:monster/wolf-rider", GOBLIN, GOBLIN_CHIEF)

        // Then
        assertEquals(expected, actual)
    }

    // Goblin, chief, king, emperor, each replacing the one before: long, and no ring.
    @Test
    fun `a reference to the first of a long chain plays its last`() {
        // Given
        val emperor = entry("bestiary:monster/goblin-emperor", replaces = GOBLIN_KING)
        val rider = entry(WOLF_RIDER, refersTo = listOf(GOBLIN))
        val bestiary = aBestiary(
            entry(GOBLIN),
            entry(BESTIARYS_CHIEF, replaces = GOBLIN),
            entry(GOBLIN_KING, replaces = BESTIARYS_CHIEF),
            emperor,
            rider,
        )
        val expected = mapOf(
            GOBLIN to emperor,
            BESTIARYS_CHIEF to emperor,
            GOBLIN_KING to emperor,
            "bestiary:monster/goblin-emperor" to emperor,
            WOLF_RIDER to rider,
        )

        // When
        val actual = libraryOf(bestiary)
            .playing(GOBLIN, BESTIARYS_CHIEF, GOBLIN_KING, "bestiary:monster/goblin-emperor", WOLF_RIDER)

        // Then
        assertEquals(expected, actual)
    }
}
