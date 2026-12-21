package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The edge a judge of the fight gives the fighter's shortbow (80 feet, out to 320 with Disadvantage) before anyone
// moves, where it reads the roll's own rules: past the normal range, and a foe beside the archer only when the party
// knows of it.

private val PLAYER = ActorId.PLAYER

/** The edge the judge gives [attacker]'s [action] at [target] in this fight. */
private fun DndState.likelyEdgeOf(attacker: ActorId, action: KnownAction.Id, target: ActorId): Edge {
    val attacking = actors.getValue(attacker)
    val known = attacking.knownActions(JUDGE_RULEBOOK).single { it.id == action }
    return likelyEdge(attacking, actors.getValue(target), known, JUDGE_RULEBOOK)
}

class LikelyEdgeTest {
    @Test
    fun `the fighter's shortbow at a goblin 85 feet off, past its normal range, is likely to shoot with disadvantage`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 22))
        val expected = Edge.Disadvantage

        // When
        val actual = fight.likelyEdgeOf(PLAYER, SHORTBOW, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's shortbow at a goblin 80 feet off, at its normal range, is likely to shoot with neither edge`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 21))
        val expected = Edge.None

        // When
        val actual = fight.likelyEdgeOf(PLAYER, SHORTBOW, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the party hasn't seen beside the fighter is not likely to hamper its shot`() {
        // Given
        val fight = aGoblinInTheDarkBesideTheFighter()
        val expected = Edge.None

        // When
        val actual = fight.likelyEdgeOf(PLAYER, SHORTBOW, GOBLIN_2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the goblin beside the fighter is likely to hamper its shot`() {
        // Given
        val fight = aGoblinInTheDarkBesideTheFighter().unfogged()
        val expected = Edge.Disadvantage

        // When
        val actual = fight.likelyEdgeOf(PLAYER, SHORTBOW, GOBLIN_2)

        // Then
        assertEquals(expected, actual)
    }
}
