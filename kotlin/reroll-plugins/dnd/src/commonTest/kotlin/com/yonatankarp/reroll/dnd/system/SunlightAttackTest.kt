package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Attack rolls in the light that harms the attacker: a creature with Sunlight Sensitivity has Disadvantage on attack
// rolls while in sunlight, and one sensitive to any Bright Light while in it. On open ground of 30 by 30, or on ground
// with Dim Light down column 10 (rows 0 to 14) and Darkness from row 15 down, under the sky in daylight or not. The
// goblins' Scimitar is +4 against the fighter's Armor Class 19; the fighter's longsword is +5 against Armor Class 15.

private val PLAYER = ActorId.PLAYER

private fun fightOn(terrain: Terrain, vararg standing: Pair<Actor, Square>): DndState = anArena(*standing, terrain = terrain)

private fun DndState.attack(attacker: ActorId, action: KnownAction.Id, target: ActorId, vararg faces: Int): Attacked {
    val dice = ScriptedDice(faces.toList())
    val result = LIGHT_RULES.runFrame(DndFrame.AttackRoll(attacker, action, target), this, dice)
    return Attacked(result.events, faces.take(faces.size - dice.left.size))
}

private val SUNLIT_GROUND = openGround(30, 30).withSunlight(true)
private val SUNLIT_SHADED_GROUND = DARKENED_GROUND.withSunlight(true)

class SunlightAttackTest {
    @Test
    fun `a sun-shy goblin in sunlight slashes with disadvantage`() {
        // Given
        val fight = fightOn(SUNLIT_GROUND, aLightShyGoblin("sun-shy") to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 4, 8, PLAYER, 19, A_MISS, setAside = 15)), listOf(15, 4))

        // When
        val actual = fight.attack(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sun-shy goblin in bright light under no sky rolls one d20`() {
        // Given
        val fight = fightOn(openGround(30, 30), aLightShyGoblin("sun-shy") to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT)), listOf(15))

        // When
        val actual = fight.attack(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sun-shy goblin in the shade of dim light on a sunlit day rolls one d20`() {
        // Given
        val fight = fightOn(SUNLIT_SHADED_GROUND, aLightShyGoblin("sun-shy") to Square(10, 4), thePlayer(SRD_FIGHTER) to Square(10, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT)), listOf(15))

        // When
        val actual = fight.attack(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sun-shy goblin is hampered by the light on its own square, not its target's`() {
        // Given: the goblin in sunlight beside the fighter in the dim column
        val fight = fightOn(SUNLIT_SHADED_GROUND, aLightShyGoblin("sun-shy") to Square(9, 4), thePlayer(SRD_FIGHTER) to Square(10, 4))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 4, 8, PLAYER, 19, A_MISS, setAside = 15)), listOf(15, 4))

        // When
        val actual = fight.attack(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bright-shy goblin in bright light under no sky slashes with disadvantage`() {
        // Given
        val fight = fightOn(openGround(30, 30), aLightShyGoblin("bright-shy") to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 4, 8, PLAYER, 19, A_MISS, setAside = 15)), listOf(15, 4))

        // When
        val actual = fight.attack(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bright-shy goblin in dim light rolls one d20`() {
        // Given
        val fight = fightOn(DARKENED_GROUND, aLightShyGoblin("bright-shy") to Square(10, 4), thePlayer(SRD_FIGHTER) to Square(10, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT)), listOf(15))

        // When
        val actual = fight.attack(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no sensitivity to light in sunlight rolls one d20`() {
        // Given
        val fight = fightOn(SUNLIT_GROUND, aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT)), listOf(15))

        // When
        val actual = fight.attack(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sun-shy fighter in sunlight swings with disadvantage`() {
        // Given
        val fight = fightOn(SUNLIT_GROUND, theSunShyFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 4))

        // When
        val actual = fight.attack(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sun-shy fighter under no sky swings with one d20`() {
        // Given
        val fight = fightOn(openGround(30, 30), theSunShyFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT)), listOf(15))

        // When
        val actual = fight.attack(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }
}
