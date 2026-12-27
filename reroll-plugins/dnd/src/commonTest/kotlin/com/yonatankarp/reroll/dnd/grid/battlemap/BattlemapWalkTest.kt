package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.MonstersOutOfReach
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.StartNotOpen
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Side
import com.yonatankarp.reroll.dnd.grid.findings
import com.yonatankarp.reroll.dnd.grid.marksOf
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether the party can walk from its first start square to beside a monster's.
class BattlemapWalkTest {
    @Test
    fun `a wall from edge to edge keeps the party from the monsters`() {
        // Given
        val written = listOf(
            ".#.",
            ".#.",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party walks between two walls that touch only at their corners`() {
        // Given
        val written = listOf(
            ".#.",
            "#..",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 2))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 3, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster standing against the far side of the wall is out of reach`() {
        // Given
        val written = listOf(
            ".#..",
            ".#..",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 4, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster further behind the wall is out of reach`() {
        // Given
        val written = listOf(
            ".#..",
            ".#..",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(3, 1))
        val expected = listOf<Finding>(MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 4, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one monster the party can walk to is enough`() {
        // Given
        val written = listOf(
            ".#..",
            ".#..",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(3, 1), Square(0, 1))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 4, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the partys first start is walked from`() {
        // Given
        val written = listOf(
            ".#..",
            ".#..",
        )
        val party = listOf(Square(3, 0), Square(0, 0))
        val monsters = listOf(Square(0, 1))
        val expected = listOf<Finding>(MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 4, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second party start beside the monsters does not help the first`() {
        // Given
        val written = listOf(
            ".#..",
            ".#..",
        )
        val party = listOf(Square(0, 0), Square(3, 0))
        val monsters = listOf(Square(3, 1))
        val expected = listOf<Finding>(MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 4, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party walks through a diagonal wall between its squares`() {
        // Given
        val written = listOf(
            "..#",
            ".#.",
            "#..",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 2))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 3, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party walks a winding way round walls`() {
        // Given
        val written = listOf(
            ".#...",
            ".#.#.",
            "...#.",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(4, 0))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 5, rows = 3, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rough ground and cover do not stop the party walking`() {
        // Given
        val written = listOf(
            ".~.",
            "htd",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 0))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party whose first start is in a wall is not also found walled in`() {
        // Given
        val written = listOf(
            "#..",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(1, 0))
        val expected = listOf<Finding>(StartNotOpen(Side.Party, Square(0, 0)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party walled into a corner cannot reach the monsters`() {
        // Given
        val written = listOf(
            ".#..",
            "##..",
            "....",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(3, 2))
        val expected = listOf<Finding>(MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 4, rows = 3, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party walled into a corner cannot reach a monster beside its walls`() {
        // Given
        val written = listOf(
            ".#..",
            "##..",
            "....",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 4, rows = 3, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }
}
