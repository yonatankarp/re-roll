package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.coverOn
import com.yonatankarp.reroll.dnd.grid.marked
import kotlin.test.Test
import kotlin.test.assertEquals

// The roadside map of the shipped goblin ambush: # pines, ~ brambles and h boulders that give half cover.
// The attacker is drawn @ and a creature c.
// The cover each square has from the attacker is drawn in its place: 0 none, 2 half, 5 three-quarters, T total.
class CoverOnTheRoadTest {
    @Test
    fun `the fighter on its start square sees the road past the boulders`() {
        // Given
        val map = ROAD.marked('@', Square(2, 5))
        val expected = listOf(
            "T50222025TT5225T",
            "5200000002220202",
            "2200000000000002",
            "0000000000000022",
            "0000000000222222",
            "0000000222222222",
            "0000000000222222",
            "0000000000000000",
            "0020000200000002",
            "522200022220005T",
            "T5222000222222TT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin on its start square sees the party side of the road`() {
        // Given
        val map = ROAD.marked('@', Square(9, 4))
        val expected = listOf(
            "T5220222T200225T",
            "5002000220000202",
            "0000000000000022",
            "2000000000000022",
            "0000000000000000",
            "0002222000000000",
            "2222222000000000",
            "2222220000000000",
            "2222200000000002",
            "522202200000005T",
            "T5202222222202TT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker in the gap between the pines sees little past them`() {
        // Given
        val map = ROAD.marked('@', Square(4, 0))
        val expected = listOf(
            "2220000222222222",
            "T20000002TTTTTTT",
            "2202220022225TTT",
            "2022222000002222",
            "2222222200000022",
            "2222222220000000",
            "2222222222000000",
            "2222222222200000",
            "2222222222220002",
            "522222222222205T",
            "T5222222222222TT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two creatures on the road give half cover to what stands behind them`() {
        // Given
        val map = ROAD.marked('c', Square(9, 4), Square(5, 5)).marked('@', Square(10, 5))
        val expected = listOf(
            "T5222222T200225T",
            "5222222220000002",
            "0022222220000022",
            "2000022222000020",
            "2222200020000000",
            "2222222000000000",
            "2222200000000000",
            "2200000000000000",
            "2000020000000002",
            "500222000000005T",
            "T5222022220002TT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker beside the far pines sees the road from the other end`() {
        // Given
        val map = ROAD.marked('@', Square(13, 9))
        val expected = listOf(
            "T5220225T200225T",
            "5222000220000202",
            "2222200000000200",
            "2222220000000000",
            "0002222000000000",
            "0000022000000000",
            "2000000000000002",
            "2222200000000025",
            "222222000000002T",
            "522222222000000T",
            "T52222222200002T",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker beside the brambles has no cover from them`() {
        // Given
        val map = ROAD.marked('@', Square(7, 2))
        val expected = listOf(
            "T52202205TT5225T",
            "5222000002220222",
            "0000000000000000",
            "2000000000000022",
            "0000000000000002",
            "0000000000000000",
            "0000022200000000",
            "0200022200000000",
            "2220222220000002",
            "520222222000005T",
            "T5222222222202TT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }
}
