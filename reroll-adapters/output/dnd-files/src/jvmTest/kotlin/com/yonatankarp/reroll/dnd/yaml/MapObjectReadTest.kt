package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import kotlin.test.Test
import kotlin.test.assertEquals

// The objects written on a small map of 4 by 3 squares, the party starting on 1,0 and the goblin warrior on 3,2.

private fun aMapWith(objects: String) = fighting(
    "{ id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior' }], battlemap: { image: assets/m.webp, imageWidth: 400, " +
        "imageHeight: 300, crop: { x: 0, y: 0, width: 400, height: 300 }, columns: 4, rows: 3, walls: ['#...', '....', '....'], " +
        "party: [[1, 0]], monsters: [[3, 2]], objects: $objects } }",
)

class MapObjectReadTest {
    @Test
    fun `an object written with its id, squares, armor class and hit points reads with no defences or threshold`() {
        // Given
        val expected = listOf(
            listOf(MapObject(MapObject.Id("crate"), setOf(Square(1, 2)), 15, 10, emptySet(), emptySet(), emptySet(), null, false)),
        )

        // When
        val actual = aMapWith("[{ id: crate, at: [[1, 2]], ac: 15, hp: 10 }]").parts().encounters.map { it.battlemap?.objects }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object reads the defences, threshold and filling written for it`() {
        // Given
        val expected = listOf(
            listOf(
                MapObject(
                    MapObject.Id("gate"), setOf(Square(1, 1), Square(2, 1)), 19, 27, setOf(DamageType.Lightning),
                    setOf(DamageType.Piercing), setOf(DamageType.Thunder), 5, true,
                ),
            ),
        )

        // When
        val actual = aMapWith(
            "[{ id: gate, at: [[1, 1], [2, 1]], ac: 19, hp: 27, immune: [lightning], resists: [piercing], vulnerable: [thunder], " +
                "threshold: 5, fills: true }]",
        ).parts().encounters.map { it.battlemap?.objects }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object reads the burst it goes off in`() {
        // Given
        val expected = listOf(MapObject.Burst(10, Ability.Dexterity, Dc.of(15), DiceExpression(4, Die.D6), DamageType.Lightning, half = true))

        // When
        val actual = aMapWith(
            "[{ id: crate, at: [[1, 2]], ac: 15, hp: 10, bursts: { radius: 10, save: dex, dc: 15, damage: 4d6, type: lightning, half: true } }]",
        ).parts().encounters.map { it.battlemap?.objects?.single()?.burst }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst with no half written takes nothing on a success`() {
        // Given
        val expected = listOf(false)

        // When
        val actual = aMapWith("[{ id: crate, at: [[1, 2]], ac: 15, hp: 10, bursts: { radius: 5, save: con, dc: 12, damage: 2d6, type: fire } }]")
            .parts().encounters.map { it.battlemap?.objects?.single()?.burst?.half }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst missing its save and with a radius of 0 is told each`() {
        // Given
        val expected = listOf(
            "0.battlemap.objects.0.bursts.radius: must be at least 1",
            "0.battlemap.objects.0.bursts.save: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"",
        )

        // When
        val actual = aMapWith("[{ id: crate, at: [[1, 2]], ac: 15, hp: 10, bursts: { radius: 0, dc: 12, damage: 2d6, type: fire } }]").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object with no squares, no armor class and hit points of 0 is told each`() {
        // Given
        val expected = listOf(
            "0.battlemap.objects.0.at: must list at least 1 item",
            "0.battlemap.objects.0.ac: missing, expected a number",
            "0.battlemap.objects.0.hp: must be at least 1",
        )

        // When
        val actual = aMapWith("[{ id: crate, at: [], hp: 0 }]").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object of a damage type the rules do not know is told at its key`() {
        // Given
        val expected = listOf(
            "0.battlemap.objects.0.immune.0: must be one of \"acid\", \"bludgeoning\", \"cold\", \"fire\", \"force\", " +
                "\"lightning\", \"necrotic\", \"piercing\", \"poison\", \"psychic\", \"radiant\", \"slashing\", \"thunder\"",
        )

        // When
        val actual = aMapWith("[{ id: crate, at: [[1, 2]], ac: 15, hp: 10, immune: [cheese] }]").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two objects of one id are told of the whole map`() {
        // Given
        val expected = listOf("0.battlemap: not written in any way allowed here")

        // When
        val actual = aMapWith("[{ id: crate, at: [[1, 2]], ac: 15, hp: 10 }, { id: crate, at: [[2, 2]], ac: 15, hp: 10 }]").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object in a wall is told of the whole map`() {
        // Given
        val expected = listOf("0.battlemap: not written in any way allowed here")

        // When
        val actual = aMapWith("[{ id: crate, at: [[0, 0]], ac: 15, hp: 10 }]").told()

        // Then
        assertEquals(expected, actual)
    }
}
