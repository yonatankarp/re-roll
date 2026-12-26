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
// wizard pregen on 5,5, goblin warriors 20 feet north, the fighter player far off on 20,20. Sleep's 10-foot sphere spans
// the four squares round a corner, so three goblins bunched together on 5,1, 6,1 and 5,2 fit in it.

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

/** Three goblins bunched together before [wizard], and a fourth far off on 20,1 with [farOff] on it. */
private fun threeGoblinsBunchedBefore(wizard: Actor, farOff: ActiveEffect? = null): DndState = theCompanionAmong(
    wizard,
    aGoblin(goblinNumbered(1)) to Square(5, 1), aGoblin(goblinNumbered(2)) to Square(6, 1), aGoblin(goblinNumbered(3)) to Square(5, 2),
    aGoblin(goblinNumbered(4), effects = listOfNotNull(farOff)) to Square(20, 1),
)

class PartySleepTest {
    @Test
    fun `a wizard knowing no magic missile puts three goblins bunched together to sleep`() {
        // Given
        val fight = theCompanionAmong(
            aWizardKnowingOnlySleep(),
            aGoblin(goblinNumbered(1)) to Square(5, 1), aGoblin(goblinNumbered(2)) to Square(6, 1),
            aGoblin(goblinNumbered(3)) to Square(5, 2),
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
        val fight = threeGoblinsBunchedBefore(aWizardKnowingOnlySleep(holding = true), farOff = theWizardsSleep(Condition.Incapacitated))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose sleep holds no one any more casts it again`() {
        // Given
        val fight = threeGoblinsBunchedBefore(aWizardKnowingOnlySleep(holding = true))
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
        val expected = 1.941655082768071

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep on three goblins bunched together is worth all three`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), Square(5, 2))
        val expected = 2.321772183115367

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
        val expected = 0.65400833145521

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
        val expected = 1.0511569824077163

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already incapacitated by sleep adds nothing`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), effects = mapOf(1 to theWizardsSleep(Condition.Incapacitated)))
        val expected = 0.6908321940229536

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second of two goblins already incapacitated by sleep adds nothing`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), effects = mapOf(2 to theWizardsSleep(Condition.Incapacitated)))
        val expected = 0.6908321940229536

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one of three goblins already incapacitated by sleep adds nothing`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), Square(5, 2), effects = mapOf(2 to theWizardsSleep(Condition.Incapacitated)))
        val expected = 1.4878902572852886

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious goblin still counts, as it is not incapacitated by name`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), Square(5, 2), effects = mapOf(1 to theWizardsSleep(Condition.Unconscious)))
        val expected = 2.5629341070502125

        // When
        val actual = fight.worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before three goblins bunched together the wizard still sends magic missile at the first`() {
        // Given
        val fight = theWizardBefore(Square(5, 1), Square(6, 1), Square(5, 2))
        val expected = Option.Id("$MAGIC_MISSILE_KEY|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
