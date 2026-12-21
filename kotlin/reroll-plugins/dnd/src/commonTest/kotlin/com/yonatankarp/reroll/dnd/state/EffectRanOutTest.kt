package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.GROVELLING
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.acidFrom
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.system.halted
import com.yonatankarp.reroll.dnd.system.putToSleep
import com.yonatankarp.reroll.dnd.system.tookThe
import com.yonatankarp.reroll.dnd.system.vexing
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The fold of what runs out: an effect that ran out goes, every copy of it and nothing else; one narrowed lasts until
// the end of its caster's turn; the turn passing or damage alone ends nothing, as the rules log what runs out with them.

private val PLAYER = ActorId.PLAYER

class EffectRanOutTest {
    @Test
    fun `a halt that ran out leaves the grovelling the same command gave`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin().withEffects(halted(), GROVELLING))
        val expected = listOf(GROVELLING)

        // When
        val actual = fight.after(DndEvent.EffectRanOut(GOBLIN, halted())).effectsOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge that ran out goes however many times the goblin bears it`() {
        // Given
        val dodge = tookThe(Tactic.Dodge, by = GOBLIN)
        val fight = aFight(fighter(PLAYER), goblin().withEffects(dodge, GROVELLING, dodge))
        val expected = listOf(GROVELLING)

        // When
        val actual = fight.after(DndEvent.EffectRanOut(GOBLIN, dodge)).effectsOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vex narrowed lasts until the end of the fighter's turn, in its place, and the acid beside it as it was`() {
        // Given
        val fight = aFight(fighter(PLAYER).withEffects(acidFrom(PLAYER), vexing(PLAYER), GROVELLING), goblin())
        val expected = listOf(acidFrom(PLAYER), vexing(PLAYER, ActiveEffect.Lasts.UntilCastersTurnEnds), GROVELLING)

        // When
        val actual = fight.after(DndEvent.EffectNarrowed(PLAYER, vexing(PLAYER))).effectsOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only an effect lasting until the end of its caster's next turn narrows`() {
        // Given
        val expected = "Only an effect lasting until the end of its caster's next turn narrows, not one lasting UntilCastersTurnEnds"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            DndEvent.EffectNarrowed(PLAYER, vexing(PLAYER, ActiveEffect.Lasts.UntilCastersTurnEnds))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passing to the goblin leaves its dodge for the rules to end`() {
        // Given
        val dodge = tookThe(Tactic.Dodge, by = GOBLIN)
        val fight = aFight(fighter(PLAYER), goblin().withEffects(dodge))
        val expected = listOf(dodge)

        // When
        val actual = fight.after(DndEvent.TurnAdvanced).effectsOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage alone leaves a sleeping goblin asleep for the rules to wake`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin().withEffects(putToSleep()))
        val expected = listOf(putToSleep())

        // When
        val actual = fight.after(DndEvent.Damaged(GOBLIN, 1, critical = false, massive = false)).effectsOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
