package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.GOBLIN_2
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.given
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.system.tookThe
import com.yonatankarp.reroll.dnd.system.withOutsider
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// How long an effect lasts as the turns pass: one lasting until its caster's next turn ends as that turn starts, and
// when the caster's place in the order is passed over (a dead or Stable caster's) or, as a round begins, when the
// caster has no place in the order; one lasting until something ends it stays.

private val PLAYER = ActorId.PLAYER
private val OUTSIDER = ActorId("outsider")

private fun DndState.effectsOnceTheTurnPasses(actor: ActorId) = after(DndEvent.TurnAdvanced).effectsOf(actor)

private fun aGoblinDodging() = goblin().withEffects(tookThe(Tactic.Dodge, by = GOBLIN))

class EffectsLastingTest {
    @Test
    fun `a goblin's dodge lasts while the turn passes to the fighter`() {
        // Given
        val fight = aFight(aGoblinDodging(), fighter(PLAYER))
        val expected = listOf(tookThe(Tactic.Dodge, by = GOBLIN))

        // When
        val actual = fight.effectsOnceTheTurnPasses(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's dodge ends as its own turn comes round`() {
        // Given
        val fight = aFight(aGoblinDodging(), fighter(PLAYER), index = 1)
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.effectsOnceTheTurnPasses(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the goblin's turn comes its mark on the fighter ends and its lasting effect stays`() {
        // Given
        val prone = given(Condition.Prone, by = GOBLIN)
        val fight = aFight(fighter(PLAYER).withEffects(prone, tookThe(Tactic.Dodge, by = GOBLIN)), goblin())
        val expected = listOf(prone)

        // When
        val actual = fight.effectsOnceTheTurnPasses(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark from a dead goblin ends as its place in the order is passed over`() {
        // Given
        val fight = aFight(
            fighter(PLAYER).withEffects(tookThe(Tactic.Dodge, by = GOBLIN)), goblin(hp = 0), goblin(GOBLIN_2),
        )
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.effectsOnceTheTurnPasses(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark from a dead goblin lasts while its place in the order is still to come`() {
        // Given
        val fight = aFight(
            fighter(PLAYER).withEffects(tookThe(Tactic.Dodge, by = GOBLIN_2)), goblin(), goblin(GOBLIN_2, hp = 0),
        )
        val expected = listOf(tookThe(Tactic.Dodge, by = GOBLIN_2))

        // When
        val actual = fight.effectsOnceTheTurnPasses(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark from a stable ally ends as its place in the order is passed over`() {
        // Given
        val fight = aFight(
            goblin().withEffects(tookThe(Tactic.Dodge, by = ALLY)), fighter(ALLY, hp = 0, successes = 3), fighter(PLAYER),
        )
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.effectsOnceTheTurnPasses(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lasting effect from a dead goblin stays as its place in the order is passed over`() {
        // Given
        val prone = given(Condition.Prone, by = GOBLIN)
        val fight = aFight(fighter(PLAYER).withEffects(prone), goblin(hp = 0), goblin(GOBLIN_2))
        val expected = listOf(prone)

        // When
        val actual = fight.effectsOnceTheTurnPasses(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marks from a dead goblin end on every creature as its place is passed over`() {
        // Given
        val fight = aFight(
            goblin().withEffects(tookThe(Tactic.Dodge, by = GOBLIN_2)), goblin(GOBLIN_2, hp = 0),
            fighter(PLAYER).withEffects(tookThe(Tactic.Dodge, by = GOBLIN_2)),
        )
        val expected = emptyList<ActiveEffect>() to emptyList<ActiveEffect>()

        // When
        val passed = fight.after(DndEvent.TurnAdvanced)
        val actual = passed.effectsOf(GOBLIN) to passed.effectsOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark from a creature with no place in the order ends as a round begins`() {
        // Given
        val fight = aFight(fighter(PLAYER).withEffects(tookThe(Tactic.Dodge, by = OUTSIDER)), goblin(), index = 1)
            .withOutsider(goblin(OUTSIDER), Square(9, 9))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.effectsOnceTheTurnPasses(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark from a creature with no place in the order lasts while the round goes on`() {
        // Given
        val fight = aFight(fighter(PLAYER).withEffects(tookThe(Tactic.Dodge, by = OUTSIDER)), goblin())
            .withOutsider(goblin(OUTSIDER), Square(9, 9))
        val expected = listOf(tookThe(Tactic.Dodge, by = OUTSIDER))

        // When
        val actual = fight.effectsOnceTheTurnPasses(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
