package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Frightened, a creature has Disadvantage on its attack rolls and checks while it can see what frightens it: in a
// fight, while that has a square, lives, and is not behind Total Cover. The fighter (longsword +5) on 5,5 attacks a
// goblin warrior (Armor Class 15) beside it on 5,4.

private val PLAYER = ActorId.PLAYER

/** The fighter on 5,5 frightened by [source], the goblin it attacks on 5,4, and [others] where given. */
private fun theFighterFrightenedBy(source: ActorId, vararg others: Pair<Actor, Square>) = anArena(
    thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Frightened, by = source))) to Square(5, 5),
    aGoblin() to Square(5, 4),
    *others,
)

/** A wall on the column x = 8 from the top row down to row 10, on a field of 30 by 30. */
private val A_WALL_DOWN_COLUMN_8 = terrainOf(List(30) { y -> if (y <= 10) "........#" + ".".repeat(21) else ".".repeat(30) })

private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

private fun DndState.longswordAtTheGoblin(vararg faces: Int) = attacked(this, PLAYER, LONGSWORD, GOBLIN, *faces)

private val A_HAMPERED_MISS = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

private val A_PLAIN_HIT = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

class FrightenedInSightTest {
    @Test
    fun `an attacker frightened of the goblin it attacks has disadvantage`() {
        // Given
        val fight = theFighterFrightenedBy(GOBLIN)
        val expected = A_HAMPERED_MISS

        // When
        val actual = fight.longswordAtTheGoblin(15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker frightened of another goblin it can see has disadvantage`() {
        // Given
        val fight = theFighterFrightenedBy(GOBLIN_2, aGoblin(GOBLIN_2) to Square(9, 9))
        val expected = A_HAMPERED_MISS

        // When
        val actual = fight.longswordAtTheGoblin(15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fear of a dead goblin gives no edge`() {
        // Given
        val fight = theFighterFrightenedBy(GOBLIN_2, aGoblin(GOBLIN_2, hp = 0) to Square(9, 9))
        val expected = A_PLAIN_HIT

        // When
        val actual = fight.longswordAtTheGoblin(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fear of a goblin behind a wall gives no edge`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Frightened, by = GOBLIN_2))) to Square(5, 5),
            aGoblin() to Square(5, 4),
            aGoblin(GOBLIN_2) to Square(9, 5),
            terrain = A_WALL_DOWN_COLUMN_8,
        )
        val expected = A_PLAIN_HIT

        // When
        val actual = fight.longswordAtTheGoblin(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fear of a goblin behind three-quarters cover still hampers`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Frightened, by = GOBLIN_2))) to Square(5, 5),
            aGoblin() to Square(5, 4),
            aGoblin(GOBLIN_2) to Square(9, 5),
            terrain = terrainOf(List(30) { if (it == 5) ".......t" + ".".repeat(22) else ".".repeat(30) }),
        )
        val expected = A_HAMPERED_MISS

        // When
        val actual = fight.longswordAtTheGoblin(15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fear of a goblin with no square gives no edge`() {
        // Given
        val fight = theFighterFrightenedBy(GOBLIN_2, aGoblin(GOBLIN_2) to Square(9, 5)).withoutSquare(GOBLIN_2)
        val expected = A_PLAIN_HIT

        // When
        val actual = fight.longswordAtTheGoblin(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fear the attacker gave itself always hampers`() {
        // Given
        val fight = theFighterFrightenedBy(PLAYER)
        val expected = A_HAMPERED_MISS

        // When
        val actual = fight.longswordAtTheGoblin(15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fear of a creature not in the run always hampers`() {
        // Given
        val fight = theFighterFrightenedBy(ActorId("nobody"))
        val expected = A_HAMPERED_MISS

        // When
        val actual = fight.longswordAtTheGoblin(15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check in a fight is hampered by fear of a goblin in sight`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Frightened, by = GOBLIN))) to Square(5, 5),
            aGoblin() to Square(9, 5),
        )
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 3, total = 6, setAside = 15), GM_OPPORTUNITY), listOf(d20(15), d20(3)))

        // When
        val actual = checkedOn(fight, PERCEPTION_TO_SPOT_THE_AMBUSH, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check in a fight is not hampered by fear of a goblin behind a wall`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Frightened, by = GOBLIN))) to Square(5, 5),
            aGoblin() to Square(9, 5),
            terrain = A_WALL_DOWN_COLUMN_8,
        )
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 15, total = 18)), listOf(d20(15)))

        // When
        val actual = checkedOn(fight, PERCEPTION_TO_SPOT_THE_AMBUSH, 15)

        // Then
        assertEquals(expected, actual)
    }
}
