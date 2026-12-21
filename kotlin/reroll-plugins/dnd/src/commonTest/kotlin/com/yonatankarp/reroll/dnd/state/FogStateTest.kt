package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.system.REARGUARD_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.THE_ROAD_SEEN_FROM_ITS_WEST
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// What the fog's events do to the state: the cells of a picture the party saw are kept, fight to fight, and a fight's
// share of damage weighed again replaces the one it had.

private val THE_ROAD = Picture.Id("assets/road-map.webp@100x100")
private val ANOTHER_PICTURE = Picture.Id("test.webp@100x100")

class FogStateTest {
    @Test
    fun `squares seen are kept under their picture`() {
        // Given
        val expected = mapOf(THE_ROAD to setOf(Square(0, 0), Square(1, 0)))

        // When
        val actual = DndState(emptyList())
            .apply(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(0, 0), Square(1, 0))))
            .revealed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares seen later join those seen before`() {
        // Given
        val expected = mapOf(THE_ROAD to setOf(Square(0, 0), Square(1, 0), Square(2, 0)))

        // When
        val actual = DndState(emptyList())
            .apply(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(0, 0), Square(1, 0))))
            .apply(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(1, 0), Square(2, 0))))
            .revealed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each picture keeps its own squares seen`() {
        // Given
        val expected = mapOf(THE_ROAD to setOf(Square(0, 0)), ANOTHER_PICTURE to setOf(Square(3, 3)))

        // When
        val actual = DndState(emptyList())
            .apply(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(0, 0))))
            .apply(DndEvent.SquaresSeen(ANOTHER_PICTURE, setOf(Square(3, 3))))
            .revealed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road seen at the roadside fight is still seen once it is over`() {
        // Given
        val expected = mapOf(THE_ROAD to THE_ROAD_SEEN_FROM_ITS_WEST)

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0").apply(DndEvent.CombatEnded).revealed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun on the road's map keeps its picture`() {
        // Given
        val expected = REARGUARD_FIGHT.battlemap?.picture

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(REARGUARD_FIGHT, "start-0").combat?.picture

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share lowered becomes the fight's share`() {
        // Given
        val expected = PartyShare.of(0.096)

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0")
            .apply(DndEvent.DamageShareLowered(PartyShare.of(0.096))).combat?.partyShare

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share lowered out of a fight changes nothing`() {
        // Given
        val expected = DndState(emptyList())

        // When
        val actual = DndState(emptyList()).apply(DndEvent.DamageShareLowered(PartyShare.of(0.096)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `states that saw different squares are not the same`() {
        // Given
        val expected = DndState(emptyList())

        // When
        val actual = DndState(emptyList()).apply(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(0, 0))))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a fight begun on a picture is not the same as one begun on none`() {
        // Given
        val begun = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0").combat
        val expected = begun?.let {
            DndEvent.CombatStarted(it.encounter, emptyList(), it.order, it.placement, it.terrain, it.options, null, null)
        }

        // When
        val actual = begun?.let {
            DndEvent.CombatStarted(
                it.encounter, emptyList(), it.order, it.placement, it.terrain, it.options, null, null, it.picture,
            )
        }

        // Then
        assertNotEquals(expected, actual)
    }
}
