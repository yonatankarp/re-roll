package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HIDEOUS_LAUGHTER
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion weighing Hideous Laughter at a goblin: the chance its Wisdom save fails times, for each of Prone and
// Incapacitated, the share of a round it hampers of what the goblin deals, for the rounds its saves likely take of the
// fight's likely rounds, less the slot's price. The wizard knowing it and Sleep on 5,5, a goblin warrior 20 feet north
// on 5,1, the fighter player far off on 20,20.

private val A_LAUGHING_WIZARD = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, listOf(HIDEOUS_LAUGHTER, SLEEP)).built())

private fun laughterAt(goblin: ActorId) =
    TurnChoice.Cast(HIDEOUS_LAUGHTER.id, TurnChoice.Cast.Aim.At(goblin, TurnChoice.Use.Looks.HitPoints(0)))

/** The wizard companion's turn before a goblin on [hp] 20 feet north, with [effects] on it. */
private fun theWizardBeforeAGoblin(hp: Int = 10, effects: List<ActiveEffect> = emptyList()): DndState =
    theCompanionAmong(A_LAUGHING_WIZARD, aGoblin(goblinNumbered(1), hp = hp, effects = effects) to Square(5, 1))

class PartyLaughterTest {
    @Test
    fun `a wizard casts hideous laughter at an unhurt goblin`() {
        // Given
        val fight = theWizardBeforeAGoblin()
        val expected = Option.Id("$HIDEOUS_LAUGHTER_KEY|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard shoots fire bolt at a goblin nearly dead rather than laugh it down`() {
        // Given
        val fight = theWizardBeforeAGoblin(hp = 3)
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hideous laughter at an unhurt goblin is worth most of its round for the rounds it likely lasts`() {
        // Given
        val fight = theWizardBeforeAGoblin()
        val expected = 1.4449180145733174

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(laughterAt(goblinNumbered(1))))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `hideous laughter at a goblin nearly dead is worth a share of its little round`() {
        // Given
        val fight = theWizardBeforeAGoblin(hp = 3)
        val expected = 0.42004101562499985

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(laughterAt(goblinNumbered(1))))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `hideous laughter at a goblin already prone is worth only its incapacitation`() {
        // Given
        val fight = theWizardBeforeAGoblin(effects = listOf(given(Condition.Prone, goblinNumbered(1))))
        val expected = 0.6034987792968751

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(laughterAt(goblinNumbered(1))))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `hideous laughter among four goblins is worth the rounds its saves likely take, short of the fight`() {
        // Given
        val fight = theCompanionAmong(
            A_LAUGHING_WIZARD,
            *(1..4).map { aGoblin(goblinNumbered(it)) to Square(3 + it, 1) }.toTypedArray(),
        )
        val expected = 1.31113488515625

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(laughterAt(goblinNumbered(1))))

        // Then
        assertEquals(expected, actual, 1e-9)
    }
}
