package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import kotlin.test.Test
import kotlin.test.assertEquals

// The doors written on a small map of 4 by 3 squares, the party starting on 1,0 and the goblin warrior on 3,2.

private fun aMapWith(objects: String) = fighting(
    "{ id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior' }], battlemap: { image: assets/m.webp, imageWidth: 400, " +
        "imageHeight: 300, crop: { x: 0, y: 0, width: 400, height: 300 }, columns: 4, rows: 3, walls: ['#...', '....', '....'], " +
        "party: [[1, 0]], monsters: [[3, 2]], objects: $objects } }",
)

class DoorReadTest {
    @Test
    fun `a door reads how it stands and the dc it is forced at`() {
        // Given
        val expected = listOf(
            listOf(
                MapObject(
                    MapObject.Id("door"), setOf(Square(1, 1)), 15, 18, emptySet(), emptySet(), emptySet(), null, true,
                    door = MapObject.Door.Locked, forceDc = Dc.of(15),
                ),
            ),
        )

        // When
        val actual = aMapWith("[{ id: door, at: [[1, 1]], ac: 15, hp: 18, fills: true, door: locked, forceDc: 15 }]")
            .parts().encounters.map { it.battlemap?.objects }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door reads each way it can stand`() {
        // Given
        val written = listOf("open", "closed", "locked")
        val expected = listOf(MapObject.Door.Open, MapObject.Door.Closed, MapObject.Door.Locked)

        // When
        val actual = written.map { standing ->
            aMapWith("[{ id: door, at: [[1, 1]], ac: 15, hp: 18, fills: true, door: $standing }]")
                .parts().encounters.single().battlemap?.objects?.single()?.door
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door that does not fill its square is told at fills`() {
        // Given
        val expected = listOf("0.battlemap.objects.0.fills: must be \"true\"")

        // When
        val actual = aMapWith("[{ id: door, at: [[1, 1]], ac: 15, hp: 18, door: closed }]").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dc to force an object that is no door is told at its key`() {
        // Given
        val expected = listOf("0.battlemap.objects.0.forceDc: not written in any way allowed here")

        // When
        val actual = aMapWith("[{ id: crate, at: [[1, 1]], ac: 15, hp: 18, fills: true, forceDc: 15 }]").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door standing in a way the rules do not know is told at its key`() {
        // Given
        val expected = listOf("0.battlemap.objects.0.door: must be one of \"open\", \"closed\", \"locked\"")

        // When
        val actual = aMapWith("[{ id: door, at: [[1, 1]], ac: 15, hp: 18, fills: true, door: ajar }]").told()

        // Then
        assertEquals(expected, actual)
    }
}
