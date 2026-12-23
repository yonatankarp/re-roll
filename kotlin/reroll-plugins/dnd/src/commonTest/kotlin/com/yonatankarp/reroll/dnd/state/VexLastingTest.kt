package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.system.vexing
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// An effect lasting until the end of its caster's next turn, as the Vex the fighter leaves on a goblin: it lasts through
// the turns before, becomes one
// lasting until the end of the caster's turn as that turn starts, and ends as it ends; like the others it ends when its
// caster's place in the order is passed over.

private val PLAYER = ActorId.PLAYER

private fun DndState.effectsOnceTheTurnPasses(times: Int, actor: ActorId = GOBLIN) =
    (1..times).fold(this) { state, _ -> state.turnPassed() }.effectsOf(actor)

private fun theFighterVexingOnItsTurn() = aFight(fighter(PLAYER), goblin().withEffects(vexing(PLAYER)))

class VexLastingTest {
    @Test
    fun `the vex lasts as the goblin's turn comes`() {
        // Given
        val expected = listOf(vexing(PLAYER))

        // When
        val actual = theFighterVexingOnItsTurn().effectsOnceTheTurnPasses(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the fighter's next turn starts the vex lasts until that turn ends`() {
        // Given
        val expected = listOf(vexing(PLAYER, ActiveEffect.Lasts.UntilCastersTurnEnds))

        // When
        val actual = theFighterVexingOnItsTurn().effectsOnceTheTurnPasses(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the vex ends as the fighter's next turn ends`() {
        // Given
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = theFighterVexingOnItsTurn().effectsOnceTheTurnPasses(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vex given on the goblin's turn lasts through the fighter's turn that comes next`() {
        // Given
        val fight = aFight(goblin().withEffects(vexing(PLAYER)), fighter(PLAYER))
        val expected = listOf(vexing(PLAYER, ActiveEffect.Lasts.UntilCastersTurnEnds))

        // When
        val actual = fight.effectsOnceTheTurnPasses(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vex given on the goblin's turn ends with the fighter's turn`() {
        // Given
        val fight = aFight(goblin().withEffects(vexing(PLAYER)), fighter(PLAYER))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.effectsOnceTheTurnPasses(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vex whose dead caster's place is passed over ends`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(ALLY, hp = 0, failures = 3), goblin().withEffects(vexing(ALLY)))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.effectsOnceTheTurnPasses(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vex lasting to the end of its dead caster's turn ends as that place is passed over`() {
        // Given
        val vex = vexing(ALLY, ActiveEffect.Lasts.UntilCastersTurnEnds)
        val fight = aFight(fighter(PLAYER), fighter(ALLY, hp = 0, failures = 3), goblin().withEffects(vex))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.effectsOnceTheTurnPasses(1)

        // Then
        assertEquals(expected, actual)
    }
}
