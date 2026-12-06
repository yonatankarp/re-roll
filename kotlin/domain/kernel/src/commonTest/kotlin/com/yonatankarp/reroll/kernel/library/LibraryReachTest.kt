package com.yonatankarp.reroll.kernel.library

import kotlin.test.Test
import kotlin.test.assertEquals

private const val MILL_GOBLIN = "the-mill:monster/mill-goblin"
private const val ARMOURYS_CLUB = "armoury:item/club"

// What a pack may replace, refer to and name is an entry of any pack it requires, the second and the third as much
// as the first, and of all that each of those requires in turn. In every test the mill reaches for the bestiary in
// all three ways: its mill goblin replaces the goblin, its miller carries the club, and it names the club.
class LibraryReachTest {
    private val millGoblin = entry(MILL_GOBLIN, replaces = GOBLIN)
    private val miller = entry(MILLER, refersTo = listOf(CLUB))
    private val club = entry(CLUB)
    private val bestiary = aBestiary(entry(GOBLIN), club)
    private val armoury = pack(ARMOURY, entry(ARMOURYS_CLUB))

    private fun theMillRequiring(vararg packs: String) =
        anAdventure(millGoblin, miller, requires = packs.toList(), names = listOf(CLUB))

    @Test
    fun `a pack reaches the second pack it requires`() {
        // Given
        val mill = theMillRequiring(ARMOURY, BESTIARY)
        val expected = mapOf(MILL_GOBLIN to millGoblin, GOBLIN to millGoblin, MILLER to miller, CLUB to club)

        // When
        val actual = libraryOf(mill, armoury, bestiary).playing(MILL_GOBLIN, GOBLIN, MILLER, CLUB)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pack reaches what the second pack it requires requires`() {
        // Given
        val mill = theMillRequiring(ARMOURY, EXPANSION)
        val expected = mapOf(MILL_GOBLIN to millGoblin, GOBLIN to millGoblin, MILLER to miller, CLUB to club)

        // When
        val actual = libraryOf(mill, armoury, anExpansion(), bestiary).playing(MILL_GOBLIN, GOBLIN, MILLER, CLUB)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pack reaches the third pack it requires`() {
        // Given
        val mill = theMillRequiring(ARMOURY, EXPANSION, BESTIARY)
        val expansion = anExpansion(requires = emptyList())
        val expected = mapOf(MILL_GOBLIN to millGoblin, GOBLIN to millGoblin, MILLER to miller, CLUB to club)

        // When
        val actual = libraryOf(mill, armoury, expansion, bestiary).playing(MILL_GOBLIN, GOBLIN, MILLER, CLUB)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pack reaches what the third pack it requires requires`() {
        // Given
        val mill = theMillRequiring(ARMOURY, HOMEBREW, EXPANSION)
        val expected = mapOf(MILL_GOBLIN to millGoblin, GOBLIN to millGoblin, MILLER to miller, CLUB to club)

        // When
        val actual = libraryOf(mill, armoury, pack(HOMEBREW), anExpansion(), bestiary)
            .playing(MILL_GOBLIN, GOBLIN, MILLER, CLUB)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pack reaches what the first pack it requires requires`() {
        // Given
        val mill = theMillRequiring(EXPANSION, ARMOURY)
        val expected = mapOf(MILL_GOBLIN to millGoblin, GOBLIN to millGoblin, MILLER to miller, CLUB to club)

        // When
        val actual = libraryOf(mill, anExpansion(), pack(ARMOURY), bestiary).playing(MILL_GOBLIN, GOBLIN, MILLER, CLUB)

        // Then
        assertEquals(expected, actual)
    }
}
