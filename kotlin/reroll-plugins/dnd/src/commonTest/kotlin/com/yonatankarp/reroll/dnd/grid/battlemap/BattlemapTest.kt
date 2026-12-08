package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.NoStarts
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.StartNotOpen
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.UnknownCode
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.WrongRowLength
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Side
import com.yonatankarp.reroll.dnd.grid.findings
import kotlin.test.Test
import kotlin.test.assertEquals

class BattlemapTest {
    @Test
    fun `a map with a start for each side on open ground is read`() {
        // Given
        val written = listOf(
            "...",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside map of the goblin ambush is read`() {
        // Given
        val written = ROAD
        val party = listOf(Square(2, 4), Square(2, 5), Square(2, 6), Square(3, 5))
        val monsters = listOf(Square(9, 4), Square(9, 6), Square(10, 5))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 16, rows = 11, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `everything wrong with a map is found in the order it is checked`() {
        // Given
        val written = listOf(
            "..?.",
            "...",
        )
        val party = emptyList<Square>()
        val monsters = listOf(Square(9, 9))
        val expected = listOf<Finding>(
            UnknownCode(row = 0),
            NoStarts(Side.Party),
            WrongRowLength(row = 1, written = 3, columns = 4),
            StartNotOpen(Side.Monsters, Square(9, 9)),
        )

        // When
        val actual = Battlemap.of(columns = 4, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }
}
