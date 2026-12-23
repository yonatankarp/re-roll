package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A monster may flee or surrender once so many of the objects on its map are destroyed, as Rudolph gives up once two of
// three power lines are. The map is 4 by 3 squares, the party starting on 1,0 and the monsters on the right-hand column.

private val GOBLIN_BOSS = requireNotNull(ContentId.parse("srd52:monster/goblin-boss"))
private const val WARRIOR = "monster: 'srd52:monster/goblin-warrior'"
private const val BOSS = "monster: 'srd52:monster/goblin-boss'"
private const val THREE_LINES = "[{ id: line-north, at: [[1, 2]], ac: 14, hp: 40 }, { id: line-east, at: [[2, 1]], ac: 14, hp: 40 }, " +
    "{ id: line-south, at: [[2, 2]], ac: 14, hp: 40 }]"

private fun theLines(vararg ids: String) = ids.map(MapObject::Id)

/** An encounter of the [lines] written, on the small map with the [objects] written on it. */
private fun onTheMap(lines: String, objects: String = THREE_LINES) = fighting(
    "{ id: e, monsters: [$lines], battlemap: { image: assets/m.webp, imageWidth: 400, imageHeight: 300, " +
        "crop: { x: 0, y: 0, width: 400, height: 300 }, columns: 4, rows: 3, walls: ['....', '....', '....'], " +
        "party: [[1, 0]], monsters: [[3, 0], [3, 1], [3, 2]], objects: $objects } }",
)

class ObjectBreakReadTest {
    @Test
    fun `a line surrenders once so many of the objects listed are destroyed`() {
        // Given
        val expected = listOf(
            DndEncounter.Fielded(GOBLIN_WARRIOR, 1, surrenders = Break.Destroyed(theLines("line-north", "line-east", "line-south"), 2)),
        )

        // When
        val actual = onTheMap("{ $WARRIOR, surrenders: { destroyed: [line-north, line-east, line-south], count: 2 } }")
            .parts().encounters.map { it.fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole line flees once the one object written is destroyed`() {
        // Given
        val expected = listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 2, flees = Break.Destroyed(theLines("line-east"), 1, group = true)))

        // When
        val actual = onTheMap("{ $WARRIOR, count: 2, flees: { destroyed: line-east, group: true } }")
            .parts().encounters.map { it.fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break waits on no more objects destroyed than it lists, each listed once`() {
        // Given
        val expected = listOf(
            "0.monsters.0.flees.count: must be at most 2",
            "0.monsters.1.surrenders.destroyed: not written in any way allowed here",
        )

        // When
        val actual = onTheMap(
            "{ $WARRIOR, flees: { destroyed: [line-north, line-east], count: 3 } }, " +
                "{ $BOSS, surrenders: { destroyed: [line-north, line-north] } }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break is either a monster falling or objects destroyed, not both`() {
        // Given
        val expected = listOf("0.monsters.1.flees: not written in any way allowed here")

        // When
        val actual = onTheMap("{ $BOSS }, { $WARRIOR, flees: { falls: 'srd52:monster/goblin-boss', destroyed: line-east } }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break waits on the destruction of an object on the map`() {
        // Given
        val expected = listOf("0.monsters: not written in any way allowed here")

        // When
        val actual = onTheMap("{ $WARRIOR, surrenders: { destroyed: [line-north, line-west] } }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break on an object is refused in an encounter with no map`() {
        // Given
        val expected = listOf("0.monsters: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIOR, surrenders: { destroyed: line-north } }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line breaking on an object that bursts is told and left out, and so is a line breaking on its fall`() {
        // Given
        val expected = listOf(
            "encounters.yaml 0.battlemap.objects.0.bursts: bursts",
            "encounters.yaml 0.monsters.0: a break on an object left out",
            "encounters.yaml 0.monsters.1: a break on a monster left out",
        ) to listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 1))

        // When
        val read = onTheMap(
            "{ $BOSS, surrenders: { destroyed: [line-north, line-east], count: 2 } }, " +
                "{ monster: 'srd52:monster/bugbear-warrior', flees: { falls: 'srd52:monster/goblin-boss' } }, { $WARRIOR }",
            objects = "[{ id: line-north, at: [[1, 2]], ac: 14, hp: 40, bursts: { radius: 10 } }, " +
                "{ id: line-east, at: [[2, 1]], ac: 14, hp: 40 }]",
        )
        val actual = read.toldNotPlayed() to read.parts().encounters.map { it.fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line breaking only on objects that stay on the map is fielded beside an object that bursts`() {
        // Given
        val expected = listOf(DndEncounter.Fielded(GOBLIN_BOSS, 1, surrenders = Break.Destroyed(theLines("line-east"))))

        // When
        val actual = onTheMap(
            "{ $BOSS, surrenders: { destroyed: line-east } }",
            objects = "[{ id: line-north, at: [[1, 2]], ac: 14, hp: 40, bursts: { radius: 10 } }, " +
                "{ id: line-east, at: [[2, 1]], ac: 14, hp: 40 }]",
        ).parts().encounters.map { it.fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object's name is told and the object stays on the map`() {
        // Given
        val expected = listOf("encounters.yaml 0.battlemap.objects.0.name: name") to listOf(theLines("line-north"))

        // When
        val read = onTheMap("{ $WARRIOR }", objects = "[{ id: line-north, name: the north power line, at: [[1, 2]], ac: 14, hp: 40 }]")
        val actual = read.toldNotPlayed() to read.parts().encounters.map { encounter -> encounter.battlemap?.objects?.map { it.id } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object's name is words`() {
        // Given
        val expected = listOf("0.battlemap.objects.0.name: must not be blank")

        // When
        val actual = onTheMap("{ $WARRIOR }", objects = "[{ id: line-north, name: ' ', at: [[1, 2]], ac: 14, hp: 40 }]").told()

        // Then
        assertEquals(expected, actual)
    }
}
