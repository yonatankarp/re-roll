package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.LightSource
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIOR = "{ monster: 'srd52:monster/goblin-warrior' }"

// The goblin warrior's encounter e on the map written [map], a YAML map of its keys.
private fun onTheMap(map: String) = fighting("{ id: e, monsters: [$WARRIOR], battlemap: $map }")

// A map written with [keys] in place of what a small map of 4 by 3 squares, cropped from a picture, writes for them.
private fun aMap(vararg keys: Pair<String, String>): String = (
    linkedMapOf(
        "image" to "assets/m.webp", "imageWidth" to "800", "imageHeight" to "600",
        "crop" to "{ x: 200, y: 100, width: 400, height: 300 }", "columns" to "4", "rows" to "3",
        "walls" to "['#.~h', 't.dx', '....']", "party" to "[[1, 0]]", "monsters" to "[[3, 2]]",
    ) + keys
    ).entries.joinToString(", ", "{ ", " }") { (key, value) -> "$key: $value" }

private fun squares(vararg xy: Pair<Int, Int>) = xy.map { (x, y) -> Square(x, y) }.toSet()

// A battle map: its ground, row by row, the squares each side starts on, and the picture it is cropped from.
class BattlemapsTest {
    @Test
    fun `a map is its ground, the starts of each side, and the part of its picture it shows`() {
        // Given
        val expected = listOf(
            MapSeen(
                GridSize(4, 3), Walls(squares(0 to 0), emptySet()), difficult = squares(2 to 0), half = squares(3 to 0),
                threeQuarters = squares(0 to 1), dim = squares(2 to 1), dark = squares(3 to 1),
                picture = Picture.of("assets/m.webp", Picture.Crop(200, 100, 400, 300), 4, 3),
                starts = mapOf(ActorId("party-1") to Square(1, 0), ActorId("monster-1") to Square(3, 2)),
            ),
        )

        // When
        val actual = onTheMap(aMap()).parts().encounters.map { it.battlemap?.seen(party = 1, monsters = 1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map's w squares are its shallow water and its W squares its deep water`() {
        // Given
        val expected = listOf(squares(1 to 1, 2 to 2) to squares(0 to 2, 1 to 2))

        // When
        val actual = onTheMap(aMap("walls" to "['#...', '.w..', 'WWw.']")).parts().encounters
            .map { it.battlemap?.terrain?.let { ground -> ground.shallow to ground.deep } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map in bright light plays as one with no light written`() {
        // Given
        val expected = onTheMap(aMap()).parts().encounters.map { it.battlemap?.seen(party = 1, monsters = 1) }

        // When
        val actual = onTheMap(aMap("light" to "bright")).parts().encounters.map { it.battlemap?.seen(party = 1, monsters = 1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dim map is dim on every square but its bright and dark ones, and dark on its dark ones`() {
        // Given
        val expected = listOf(squares(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 1 to 2, 2 to 2, 3 to 2) to squares(3 to 1))

        // When
        val actual = onTheMap(aMap("light" to "dim", "walls" to "['#.~b', 't.dx', 'b...']")).parts().encounters
            .map { it.battlemap?.terrain?.let { ground -> ground.dim to ground.dark } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dark map is dark on every square but its bright and dim ones, and dim on its dim ones`() {
        // Given
        val expected = listOf(squares(2 to 1) to squares(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 3 to 1, 1 to 2, 2 to 2, 3 to 2))

        // When
        val actual = onTheMap(aMap("light" to "dark", "walls" to "['#.~b', 't.dx', 'b...']")).parts().encounters
            .map { it.battlemap?.terrain?.let { ground -> ground.dim to ground.dark } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map with no light of its own is bright on its b squares as on its open ones`() {
        // Given
        val expected = onTheMap(aMap("walls" to "['#...', 't.dx', '....']")).parts().encounters.map { it.battlemap?.seen(party = 1, monsters = 1) }

        // When
        val actual = onTheMap(aMap("walls" to "['#.b.', 't.dx', 'b...']")).parts().encounters.map { it.battlemap?.seen(party = 1, monsters = 1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light the rules do not know is refused`() {
        // Given
        val expected = listOf("0.battlemap.light: must be one of \"bright\", \"dim\", \"dark\"")

        // When
        val actual = onTheMap(aMap("light" to "moonlit")).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under the sky in daylight a dim map is in sunlight on its bright squares alone`() {
        // Given
        val expected = listOf(squares(3 to 0, 0 to 2))

        // When
        val actual = onTheMap(aMap("light" to "dim", "walls" to "['#.~b', 't.dx', 'b...']")).parts().encounters.map { encounter ->
            encounter.battlemap?.terrain?.withSunlight(true)?.let { ground ->
                (0 until 4).flatMap { x -> (0 until 3).map { y -> Square(x, y) } }.filter(ground::inSunlight).toSet()
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map's fixed lights are each its square and the feet of bright and of dim light it sheds`() {
        // Given
        val expected = listOf(listOf(LightSource(Square(2, 2), 10, 5), LightSource(Square(0, 2), 0, 0)))

        // When
        val actual = onTheMap(aMap("lights" to "[{ at: [2, 2], bright: 10, dim: 5 }, { at: [0, 2], bright: 0, dim: 0 }]")).parts()
            .encounters.map { it.battlemap?.lights }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map with no lights written has none`() {
        // Given
        val expected = listOf(emptyList<LightSource>())

        // When
        val actual = onTheMap(aMap()).parts().encounters.map { it.battlemap?.lights }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map whose lights are written wrongly is not built, so nothing else is found wrong on it`() {
        // Given
        val expected = listOf("0.battlemap.lights: expected a list, found text")

        // When
        val actual = onTheMap(aMap("lights" to "lamp", "monsters" to "[[9, 9]]")).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light off the map's columns or its rows, or one shedding less than no feet, is refused`() {
        // Given
        val expected = listOf(
            "0.battlemap.lights.1.dim: must be at least 0",
            "0.battlemap.lights.0: not written in any way allowed here",
            "0.battlemap.lights.1: not written in any way allowed here",
        )

        // When
        val actual = listOf(
            onTheMap(aMap("lights" to "[{ at: [1, 1], bright: 5, dim: 5 }, { at: [1, 1], bright: 5, dim: -5 }]")),
            onTheMap(aMap("lights" to "[{ at: [4, 0], bright: 5, dim: 5 }, { at: [0, 3], bright: 5, dim: 5 }]")),
        ).flatMap { it.told() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map is 2 to 60 squares each way, of rows of known codes, with a start for each side, and a row for each`() {
        // Given
        val expected = listOf(
            "0.battlemap.columns: must be at least 2",
            "0.battlemap.rows: must be at most 60",
            "0.battlemap.walls.1: not written in any way allowed here",
            "0.battlemap.party: must list at least 1 item",
            "0.battlemap.monsters: must list at least 1 item",
            "0.battlemap: not written in any way allowed here",
        )

        // When
        val actual = onTheMap(
            aMap("columns" to "1", "rows" to "61", "walls" to "['#', '?']", "party" to "[]", "monsters" to "[]"),
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map is told its crop past the picture, then how its rows and starts fit, as a whole`() {
        // Given
        val expected = List(3) { "0.battlemap: not written in any way allowed here" }

        // When
        val actual = onTheMap(
            aMap(
                "imageWidth" to "500", "walls" to "['#.~h', 't.dx']", "monsters" to "[[3, 2], [9, 9]]",
            ),
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a side with no start is told before a crop past the picture`() {
        // Given
        val expected = listOf("0.battlemap.party: must list at least 1 item", "0.battlemap: not written in any way allowed here")

        // When
        val actual = onTheMap(aMap("imageWidth" to "500", "party" to "[]")).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map is told its crop past the bottom of the picture`() {
        // Given
        val expected = listOf("0.battlemap: not written in any way allowed here")

        // When
        val actual = onTheMap(aMap("imageHeight" to "350")).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map whose party cannot walk to any monster is told so as a whole`() {
        // Given
        val expected = listOf("0.battlemap: not written in any way allowed here")

        // When
        val actual = onTheMap(aMap("walls" to "['....', '####', '....']", "party" to "[[0, 0]]", "monsters" to "[[0, 2]]")).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map whose row runs past its last column is told so as a whole, though its size and starts are good`() {
        // Given
        val expected = listOf("0.battlemap: not written in any way allowed here")

        // When
        val actual = onTheMap(aMap("walls" to "['#.~h#', 't.dx', '....']")).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map has as many monster starts as the monsters it fields`() {
        // Given
        val expected = listOf("0.battlemap.monsters: must list at least 2 items")

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior', count: 2 }], battlemap: ${aMap()} }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start square is a column and a row, each a whole number from 0`() {
        // Given
        val expected = listOf(
            "0.battlemap.party.0: must list at least 2 items",
            "0.battlemap.party.1: not written in any way allowed here",
            "0.battlemap.party.2.0: must be at least 0",
            "0.battlemap.party.3: expected a list, found text",
            "0.battlemap.party.4.0: must be a whole number",
        )

        // When
        val actual = onTheMap(aMap("party" to "[[0], [1, 2, 3], [-1, 0], a, [1.5, 0]]")).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture is at least 1 pixel each way and its crop starts inside it`() {
        // Given
        val expected = listOf(
            "0.battlemap.imageWidth: must be at least 1",
            "0.battlemap.crop.x: must be at least 0",
            "0.battlemap.crop.height: must be at least 1",
        )

        // When
        val actual = onTheMap(aMap("imageWidth" to "0", "crop" to "{ x: -1, y: 0, width: 400, height: 0 }")).told()

        // Then
        assertEquals(expected, actual)
    }
}
