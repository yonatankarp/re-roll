package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.MonstersOutOfReach
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.NoStarts
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.StartNotOpen
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Side
import com.yonatankarp.reroll.dnd.grid.findings
import com.yonatankarp.reroll.dnd.grid.marksOf
import kotlin.test.Test
import kotlin.test.assertEquals

class BattlemapStartsTest {
    @Test
    fun `a map with no start for the party is refused`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = emptyList<Square>()
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(NoStarts(Side.Party))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map with no start for the monsters is refused and the party has no monster to walk to`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = emptyList<Square>()
        val expected = listOf<Finding>(NoStarts(Side.Monsters), MonstersOutOfReach)

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map with no starts at all is refused for each side`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = emptyList<Square>()
        val monsters = emptyList<Square>()
        val expected = listOf<Finding>(NoStarts(Side.Party), NoStarts(Side.Monsters))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party start in a wall is refused`() {
        // Given
        val written = listOf(
            "#..",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(StartNotOpen(Side.Party, Square(0, 0)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster start in a wall is refused`() {
        // Given
        val written = listOf(
            "...",
            "..#",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(StartNotOpen(Side.Monsters, Square(2, 1)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party start past the last column is refused`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(3, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(StartNotOpen(Side.Party, Square(3, 0)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party start below the last row is refused`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(0, 2))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(StartNotOpen(Side.Party, Square(0, 2)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster start off the map is refused`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 2))
        val expected = listOf<Finding>(StartNotOpen(Side.Monsters, Square(2, 2)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each start off the map is found among good ones the partys first`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(0, 0), Square(5, 5), Square(1, 1))
        val monsters = listOf(Square(9, 9), Square(2, 1))
        val expected = listOf<Finding>(
            StartNotOpen(Side.Party, Square(5, 5)),
            StartNotOpen(Side.Monsters, Square(9, 9)),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `starts in walls are found for each side in the order listed`() {
        // Given
        val written = listOf(
            "#.#",
            "...",
        )
        val party = listOf(Square(0, 0), Square(2, 0))
        val monsters = listOf(Square(0, 0), Square(1, 0))
        val expected = listOf<Finding>(
            StartNotOpen(Side.Party, Square(0, 0)),
            StartNotOpen(Side.Party, Square(2, 0)),
            StartNotOpen(Side.Monsters, Square(0, 0)),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the two sides may start on the same square`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(0, 0))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two of the party may be given the same start`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(1, 1), Square(1, 1))
        val monsters = listOf(Square(2, 1))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party whose only start is off the map is not also found walled in`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(5, 5))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(StartNotOpen(Side.Party, Square(5, 5)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party whose first start is off the map is not walked from its second`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(5, 5), Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(StartNotOpen(Side.Party, Square(5, 5)))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every monster start not open is found, the first, a middle one and the last`() {
        // Given
        val written = listOf(
            "..#.",
            "...#",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 0), Square(1, 1), Square(9, 9), Square(1, 0), Square(3, 1))
        val expected = listOf<Finding>(
            StartNotOpen(Side.Monsters, Square(2, 0)),
            StartNotOpen(Side.Monsters, Square(9, 9)),
            StartNotOpen(Side.Monsters, Square(3, 1)),
        )

        // When
        val actual = Battlemap.of(columns = 4, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party start in a wall that is listed twice is found twice`() {
        // Given
        val written = listOf(
            "..#",
            "...",
        )
        val party = listOf(Square(0, 0), Square(2, 0), Square(1, 1), Square(2, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(
            StartNotOpen(Side.Party, Square(2, 0)),
            StartNotOpen(Side.Party, Square(2, 0)),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each bad monster start is found, one in a wall and one off the map`() {
        // Given
        val written = listOf(
            "..#",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 0), Square(5, 1), Square(2, 1))
        val expected = listOf<Finding>(
            StartNotOpen(Side.Monsters, Square(2, 0)),
            StartNotOpen(Side.Monsters, Square(5, 1)),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bad party start written twice is found twice`() {
        // Given
        val written = listOf(
            "#..",
            "...",
        )
        val party = listOf(Square(0, 0), Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(
            StartNotOpen(Side.Party, Square(0, 0)),
            StartNotOpen(Side.Party, Square(0, 0)),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }
}
