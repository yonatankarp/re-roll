package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Vex gives Advantage only on the next attack roll its giver makes against the creature it vexed: an ally attacking that
// creature, or the giver attacking another, rolls one d20 and leaves the Vex in place. The fighter on 5,5 (longsword),
// the goblin warrior it vexed on 5,4, another goblin warrior on 6,5 and the ally on 4,4, beside the vexed goblin.

private val PLAYER = ActorId.PLAYER
private val OTHER_GOBLIN = ActorId("other-goblin")

private fun aFightWithAVexedGoblin() = anArena(
    thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(effects = listOf(vexing(PLAYER))) to Square(5, 4),
    aGoblin(OTHER_GOBLIN) to Square(6, 5), anAlly() to Square(4, 4),
)

/** The d20s [attacker]'s attack at [target] took, and whether it ended any effect. */
private fun rolling(attacker: ActorId, action: KnownAction.Id, target: ActorId): Pair<List<Int>, Boolean> {
    val attacked = attacked(aFightWithAVexedGoblin(), attacker, action, target, 3, 15)
    return attacked.rolls to attacked.events.any { (it as? Occurrence.Own)?.event is DndEvent.EffectEnded }
}

class VexTargetTest {
    @Test
    fun `an ally attacking the goblin the fighter vexed rolls one d20 and leaves the vex`() {
        // Given
        val expected = listOf(3) to false

        // When
        val actual = rolling(ALLY, KnownAction.Id.UnarmedStrike, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter attacking another goblin rolls one d20 and leaves the vex`() {
        // Given
        val expected = listOf(3) to false

        // When
        val actual = rolling(PLAYER, LONGSWORD, OTHER_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter attacking the goblin it vexed rolls two d20s and spends the vex`() {
        // Given
        val expected = listOf(3, 15) to true

        // When
        val actual = rolling(PLAYER, LONGSWORD, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
