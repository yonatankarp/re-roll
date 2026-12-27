package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature that both climbs and swims crosses rubble as a climber and deep water as a swimmer on one move; and one
// that swims goes after a foe by the water where walking round it would be longer. The second's ground, a wall between a
// strip of open ground above and a strip of deep water below, each running from the fighter on the left to a goblin on
// the right:
//   ..........
//   .########.
//   @WWWWWWWWg

private val PLAYER = ActorId.PLAYER

private fun theLakeShore(fighter: Actor): DndState {
    val deep = (1..8).map { Square(it, 2) }.toSet()
    val walls = (1..8).map { Square(it, 1) }.toSet()
    val terrain = Terrain(GridSize(10, 3), Walls(walls, emptySet()), emptySet(), emptySet(), emptySet(), deep = deep)
    val combat = Combat(
        A_FIGHT, listOf(PLAYER, GOBLIN), 0, 1, placed(10, 3, PLAYER to Square(0, 2), GOBLIN to Square(9, 2)), terrain,
        NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(),
    )
    return DndState(listOf(fighter, aGoblin()), combat = combat)
}

class ClimbingSwimmerTest {
    @Test
    fun `a fighter that climbs and swims crosses rubble then deep water at the cost of open ground`() {
        // Given
        val fight = aStripFight(".~W.", aSwimmingFighter(A_CLIMBING_SWIMMING_FIGHTER), at = 0)
        val expected = listOf("1/5", "2/10", "3/15")

        // When
        val actual = fight.swimsOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that swims goes after a goblin across the deep water rather than round the wall`() {
        // Given
        val fight = theLakeShore(aSwimmingFighter(A_SWIMMING_FIGHTER))
        val expected = 2

        // When
        val actual = fight.stepToward(fight.actors.getValue(PLAYER), SWIM_RULEBOOK)?.y

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that cannot swim goes after a goblin round the wall rather than across the deep water`() {
        // Given
        val fight = theLakeShore(aSwimmingFighter())
        val expected = 0

        // When
        val actual = fight.stepToward(fight.actors.getValue(PLAYER), SWIM_RULEBOOK)?.y

        // Then
        assertEquals(expected, actual)
    }
}
