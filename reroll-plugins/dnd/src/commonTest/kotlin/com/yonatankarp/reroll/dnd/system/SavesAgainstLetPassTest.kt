package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Saves against a spell's damage, read from a save, that no longer fit the fight are let pass: no target saves, and
// what an earlier failure released (here the fight's end checked) still happens. A target gone makes no save of its
// own. A rival wizard on 5,6 knowing [spell], a goblin warrior on 5,5 and the wizard on 5,4.

private val RIVAL = ActorId("rival")
private val NOBODY = ActorId("nobody")

private val NINE_THUNDER = mapOf(DamageType.Thunder to 9)

private val RELEASED: List<DndFrame> = listOf(DndFrame.CheckCombatEnd)

private val LET_PASS = emptyList<Occurrence<DndEvent>>() to listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.CheckCombatEnd))

private fun aRivalKnowing(spell: Spell): DndState {
    val rival = asACompanion(aWizardOnlyKnowing(spell, 1, 20), RIVAL, Actor.Side.Enemy)
    return anArena(aWizard(1) to Square(5, 4), aGoblin() to Square(5, 5), rival to Square(5, 6))
}

private fun DndState.savingAgainst(caster: ActorId, spell: Spell, targets: List<ActorId>) =
    ARENA_RULES.runFrame(DndFrame.SavesAgainst(caster, spell.id, NINE_THUNDER, targets, RELEASED), this, ScriptedDice(listOf(3)))

class SavesAgainstLetPassTest {
    @Test
    fun `saves against a caster no longer in the fight are let pass`() {
        // Given
        val fight = aRivalKnowing(THUNDERWAVE)
        val expected = LET_PASS

        // When
        val actual = fight.savingAgainst(NOBODY, THUNDERWAVE, listOf(GOBLIN)).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves against a spell the caster does not know are let pass`() {
        // Given
        val fight = aRivalKnowing(MAGIC_MISSILE)
        val expected = LET_PASS

        // When
        val actual = fight.savingAgainst(RIVAL, THUNDERWAVE, listOf(GOBLIN)).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves against a spell that makes no save are let pass`() {
        // Given
        val fight = aRivalKnowing(MAGIC_MISSILE)
        val expected = LET_PASS

        // When
        val actual = fight.savingAgainst(RIVAL, MAGIC_MISSILE, listOf(GOBLIN)).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves against a spell that deals no damage on a failed save are let pass`() {
        // Given
        val fight = aRivalKnowing(COMMAND)
        val expected = LET_PASS

        // When
        val actual = fight.savingAgainst(RIVAL, COMMAND, listOf(GOBLIN)).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target no longer in the fight makes no save, and the next target saves`() {
        // Given
        val fight = aRivalKnowing(THUNDERWAVE)
        val expected = listOf(3)

        // When
        val actual = naturalsOf(fight.savingAgainst(RIVAL, THUNDERWAVE, listOf(NOBODY, GOBLIN)).events)

        // Then
        assertEquals(expected, actual)
    }
}
