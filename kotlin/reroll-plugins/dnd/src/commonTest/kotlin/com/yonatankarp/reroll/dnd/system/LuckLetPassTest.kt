package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Luck Point chosen where none can be spent, as a damaged save may hold or a creature may choose after its last was
// spent, is let pass: the roll is made as it is, with one d20, and nothing is spent. The wizard keeping its
// Concentration (DC 10), making a Death Saving Throw while dying, and a rival's Thunderwave (9 Thunder) at a goblin.

private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")

private val KEEPING_CONCENTRATION = DndFrame.ConcentrationSave(PLAYER, Dc.of(10))

private fun aConcentratingWizard(wizard: Actor): DndState = anArena(wizard.copy(concentratingOn = BLESSING) to Square(5, 5), aGoblin() to Square(5, 4))

/** A wizard of the other side knowing Thunderwave on 5,6, beside the goblin on 5,5 and the player on 5,4. */
private fun aRivalThunderingAtTheGoblin(): DndState {
    val wizard = aWizardOnlyKnowing(THUNDERWAVE, 1, 20)
    val rival = asACompanion(wizard, RIVAL, Actor.Side.Enemy)
    return anArena(aLuckyWizard() to Square(5, 4), aGoblin() to Square(5, 5), rival to Square(5, 6))
}

class LuckLetPassTest {
    @Test
    fun `a point chosen for a concentration save after every point was spent rolls one d20 and spends nothing`() {
        // Given
        val fight = aConcentratingWizard(aLuckyWizard(spent = 3))
        val expected = listOf(3) to emptyList<Any>()

        // When
        val events = ARENA_RULES.runFrame(KEEPING_CONCENTRATION.lucked(Luck.Spent), fight, ScriptedDice(listOf(3))).events
        val actual = naturalsOf(events) to events.filter { it == luckSpentBy(PLAYER) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point answered after the last was spent plays as rolling as it is`() {
        // Given
        val fight = aConcentratingWizard(aLuckyWizard(spent = 3))
        val answered = LuckOffer(PLAYER, Passive.Lucky.Test.Save, KEEPING_CONCENTRATION, 1).answered(LuckOffer.SPEND.id)
        val expected = listOf(3) to emptyList<Any>()

        // When
        val events = ARENA_RULES.runFrame(answered, fight, ScriptedDice(listOf(3))).events
        val actual = naturalsOf(events) to events.filter { it == luckSpentBy(PLAYER) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point chosen for the death saving throw of a wizard without lucky rolls one d20`() {
        // Given
        val fight = anArena(aWizard(1).copy(hp = 0) to Square(5, 5), aGoblin() to Square(5, 2))
        val expected = listOf(3)

        // When
        val events = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.DeathSave, Luck.Spent), fight, ScriptedDice(listOf(3))).events
        val actual = naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point chosen for a thunderwave's first target, a goblin without lucky, has it roll one d20`() {
        // Given
        val fight = aRivalThunderingAtTheGoblin()
        val frame = DndFrame.SavesAgainst(RIVAL, THUNDERWAVE.id, mapOf(DamageType.Thunder to 9), listOf(GOBLIN), emptyList(), Luck.Spent)
        val expected = listOf(3)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(frame, fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }
}
