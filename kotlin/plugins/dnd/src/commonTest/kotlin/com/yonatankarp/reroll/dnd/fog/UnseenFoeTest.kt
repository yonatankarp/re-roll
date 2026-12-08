package com.yonatankarp.reroll.dnd.fog

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.aFoggedFight
import com.yonatankarp.reroll.dnd.system.aGoblin
import com.yonatankarp.reroll.dnd.system.thePlayer
import com.yonatankarp.reroll.dnd.system.unfogged
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Which creatures the party is not told of in the room with a wall down column 6 but for its door on row 3: a foe it
// does not see now, in a fight in fog.

/** The fighter in the corner on 1,0 and a goblin on [goblinAt]. */
private fun theFighterAndAGoblinOn(goblinAt: Square) =
    aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to goblinAt)

class UnseenFoeTest {
    @Test
    fun `a goblin behind the wall is an unseen foe`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(9, 1))

        // When
        val actual = fight.unseenFoe(GOBLIN, SRD_RULEBOOK)

        // Then
        assertTrue(actual)
    }

    @Test
    fun `a goblin in the fighters half of the room is seen`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(3, 1))

        // When
        val actual = fight.unseenFoe(GOBLIN, SRD_RULEBOOK)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `the fighter is never an unseen foe`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(9, 1))

        // When
        val actual = fight.unseenFoe(ActorId.PLAYER, SRD_RULEBOOK)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `a goblin behind the wall in a fight with no fog is not unseen`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(9, 1)).unfogged()

        // When
        val actual = fight.unseenFoe(GOBLIN, SRD_RULEBOOK)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `a creature not in the run is not an unseen foe`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(9, 1))

        // When
        val actual = fight.unseenFoe(ActorId("stranger"), SRD_RULEBOOK)

        // Then
        assertFalse(actual)
    }
}
