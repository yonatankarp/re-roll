package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rules read of each fighter on the board: how far its melee reaches, and the cover it has against Hollis
// Brand, with the Armor Class a foe has once that cover is counted in, as the old board's shield and armour said it.

/** Hollis on 0,0 and a goblin warrior on 4,0 of the row [row] draws, h for half cover and t for three-quarters. */
private fun theGoblinAcross(row: String): Combat.Fighter =
    theFightAt(aFightOn(groundOf(listOf(row)), HOLLIS to Square(0, 0), aGoblin() to Square(4, 0)))?.fighters.orEmpty().first { it.id == GOBLIN }

class ShieldsTest {
    @Test
    fun `a goblin in the open has no shield and shows its own armor class`() {
        // Given
        val expected = null to "Armor Class 15"

        // When
        val actual = theGoblinAcross(".....").let { it.cover to it.armour }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind half cover shows a +2 shield and its armor class with the cover counted in`() {
        // Given
        val expected = Combat.Cover("+2", "Half cover: +2 to AC and Dexterity saves") to "Armor Class 17, with half cover"

        // When
        val actual = theGoblinAcross("..h..").let { it.cover to it.armour }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind three-quarters cover shows a +5 shield and its armor class with the cover counted in`() {
        // Given
        val expected = Combat.Cover("+5", "Three-quarters cover: +5 to AC and Dexterity saves") to "Armor Class 20, with three-quarters cover"

        // When
        val actual = theGoblinAcross("..t..").let { it.cover to it.armour }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall at the goblin's shoulder covers the goblin from hollis, though it would not cover hollis from the goblin`() {
        // Given
        val expected = Combat.Cover("+2", "Half cover: +2 to AC and Dexterity saves")

        // When
        val fight = aFightOn(groundOf(listOf(".....", "...#.", ".....")), HOLLIS to Square(0, 0), aGoblin() to Square(4, 2))
        val actual = theFightAt(fight)?.fighters.orEmpty().first { it.id == GOBLIN }.cover

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's own token has no shield against hollis`() {
        // Given
        val expected = null

        // When
        val actual = theFightAt(aFightOn(groundOf(listOf("..h..")), aGoblin() to Square(4, 0), HOLLIS to Square(0, 0)))
            ?.fighters.orEmpty().first { it.id == ActorId.PLAYER }.cover

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a standing fighter's melee reaches one square, a goblin downed none`() {
        // Given
        val expected = listOf(1, 1, null)

        // When
        val fight = aFightOn(openGround(6, 6), HOLLIS to Square(0, 0), aGoblin() to Square(3, 3), aGoblin(GOBLIN_2, hp = 0) to Square(5, 5))
        val actual = theFightAt(fight)?.fighters.orEmpty().map { it.reach }

        // Then
        assertEquals(expected, actual)
    }
}
