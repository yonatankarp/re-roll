package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion weighing Sleep: aimed where it catches the most standing foes it knows of, each worth the chance its
// Wisdom save fails times most of a round of what it deals, over the fight's likely rounds, less the slot's price. The
// wizard pregen on 5,5, goblin warriors 20 feet north, the fighter player far off on 20,20.

private val SLEEP_AIMED = TurnChoice.Cast(SLEEP.id, TurnChoice.Cast.Aim.Area)

private val A_WIZARD = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1).built())

/** The wizard companion's turn with goblins numbered from 1 on [squares], each with the [effects] given by its number. */
private fun theWizardBefore(vararg squares: Square, effects: Map<Int, ActiveEffect> = emptyMap()): DndState =
    theCompanionAmong(
        A_WIZARD,
        *squares.mapIndexed { index, square ->
            aGoblin(goblinNumbered(index + 1), effects = listOfNotNull(effects[index + 1])) to square
        }.toTypedArray(),
    )

/** [condition] on a goblin from the wizard companion's Sleep. */
private fun theWizardsSleep(condition: Condition) = ActiveEffect(
    SLEEPING, ALLY, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.WhileConcentrating,
)

/** The wizard companion knowing Sleep and no other levelled spell, concentrating on its Sleep when [holding]. */
private fun aWizardKnowingOnlySleep(holding: Boolean = false) = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, listOf(SLEEP)).built())
    .let { if (holding) it.copy(concentratingOn = SLEEPING) else it }

/** Three goblins in a row before [wizard], and a fourth far off on 20,1 with [farOff] on it. */
private fun threeGoblinsInARowBefore(wizard: Actor, farOff: ActiveEffect? = null): DndState = theCompanionAmong(
    wizard,
    aGoblin(goblinNumbered(1)) to Square(4, 1), aGoblin(goblinNumbered(2)) to Square(5, 1), aGoblin(goblinNumbered(3)) to Square(6, 1),
    aGoblin(goblinNumbered(4), effects = listOfNotNull(farOff)) to Square(20, 1),
)

class PartySleepTest {
    @Test
    fun `a wizard knowing no magic missile puts three goblins in a row to sleep`() {
        // Given
        val fight = theCompanionAmong(
            aWizardKnowingOnlySleep(),
            aGoblin(goblinNumbered(1)) to Square(4, 1), aGoblin(goblinNumbered(2)) to Square(5, 1),
            aGoblin(goblinNumbered(3)) to Square(6, 1),
        )
        val expected = Option.Id("$SLEEP_KEY|aim")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose sleep still holds a goblin casts fire bolt rather than sleep again`() {
        // Given
        val fight = threeGoblinsInARowBefore(aWizardKnowingOnlySleep(holding = true), farOff = theWizardsSleep(Condition.Incapacitated))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose sleep holds no one any more casts it again`() {
        // Given
        val fight = threeGoblinsInARowBefore(aWizardKnowingOnlySleep(holding = true))
        val expected = Option.Id("$SLEEP_KEY|aim")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep on two goblins side by side is worth both their saves`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1))
        val expected = 1.8355627764968205

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep on three goblins in a row is worth all three`() {
        // Given
        val fight = theWizardBefore(Square(4, 1), Square(5, 1), Square(6, 1))
        val expected = 2.235106215379564

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep on a lone goblin is worth little more than a cantrip`() {
        // Given
        val fight = theWizardBefore(Square(5, 1))
        val expected = 0.8846578125000002

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three goblins too far apart for one sphere are worth one`() {
        // Given
        val fight = theWizardBefore(Square(1, 1), Square(5, 1), Square(9, 1))
        val expected = 0.6484312817858133

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no attack caught beside another is worth a quarter of an average foes round`() {
        // Given
        val fight = theCompanionAmong(
            A_WIZARD, aGoblin(goblinNumbered(1)) to Square(5, 1), aGoblin(ActorId("h"), statBlock = HARMLESS) to Square(6, 1),
        )
        val expected = 0.9866234754962757

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already incapacitated by sleep adds nothing`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), effects = mapOf(1 to theWizardsSleep(Condition.Incapacitated)))
        val expected = 0.6455565763015075

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second of two goblins already incapacitated by sleep adds nothing`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), effects = mapOf(2 to theWizardsSleep(Condition.Incapacitated)))
        val expected = 0.6455565763015075

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the middle of three goblins already incapacitated by sleep adds nothing`() {
        // Given
        val fight = theWizardBefore(Square(4, 1), Square(5, 1), Square(6, 1), effects = mapOf(2 to theWizardsSleep(Condition.Incapacitated)))
        val expected = 1.4417687485826884

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious goblin still counts, as it is not incapacitated by name`() {
        // Given
        val fight = theWizardBefore(Square(4, 1), Square(5, 1), Square(6, 1), effects = mapOf(1 to theWizardsSleep(Condition.Unconscious)))
        val expected = 2.309181691295844

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before three goblins in a row the wizard still sends magic missile at the first`() {
        // Given
        val fight = theWizardBefore(Square(4, 1), Square(5, 1), Square(6, 1))
        val expected = Option.Id("$MAGIC_MISSILE_KEY|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
