package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save whose second failure leaves something worse, as SRD 5.2.1 prints the gorgon's Petrifying Breath
// and the brass and silver dragons' breaths: the first failure's condition is saved against again at the end of the
// target's next turn, a success ending it and a failure leaving the worse one in its place. The breather of stone
// (FailureFixture) and a companion adding nothing to its save.

private const val STONE_BREATH = 0
private const val SLEEP_BREATH = 1
private const val NUMBING_BREATH = 2
private const val BINDING_BREATH = 4

private fun theBreathing(): DndState = theRuinFacing(A_BREATHER_OF_STONE, aCompanionOf(A_SHRUB))

private fun aSaveAgainstTheBreath(natural: Int) = aSave(ALLY, Ability.Constitution, 13, natural, natural)

private fun breathing(place: Int) = ActiveEffect.Source.ofPrinted(place)

/** The companion's own turn in round [round], the breath printed at [place] having caught it in the first. */
private fun caughtByTheBreath(place: Int, round: Int = 1): DndState {
    val breathing = theBreathing()
    return breathing.afterAll(breathing.ruinedBy(place, ALLY, 5)).atTurnOf(ALLY, round)
}

/** The companion's turn in the second round, its second failure against the breath printed at [place] behind it. */
private fun worseOffFrom(place: Int): DndState {
    val caught = caughtByTheBreath(place)
    return caught.afterAll(caught.endingTheTurn(5)).atTurnOf(ALLY, round = 2)
}

private fun DndState.conditionsOfTheCompanion(): List<Condition> =
    actors.getValue(ALLY).effects.mapNotNull { (it.what as? ActiveEffect.What.Has)?.condition }

class SecondFailureTest {
    @Test
    fun `a first failure against the stone breath restrains for a minute, to be saved against again`() {
        // Given
        val restrained = ActiveEffect(
            breathing(STONE_BREATH), THE_RUIN, ActiveEffect.What.Has(Condition.Restrained), ActiveEffect.Lasts.UntilEnded,
            ActiveEffect.RunsOut(THE_RUIN, 11),
            repeats = ActiveEffect.RepeatedSave(Ability.Constitution, Dc.of(13), worse = Condition.Petrified),
        )
        val expected = DndEvent.EffectAdded(ALLY, restrained)

        // When
        val actual = theBreathing().ruinedBy(STONE_BREATH, ALLY, 12).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second failure ends the restraint and petrifies for a minute from then, with no more saves`() {
        // Given
        val petrified = ActiveEffect(
            breathing(STONE_BREATH), THE_RUIN, ActiveEffect.What.Has(Condition.Petrified), ActiveEffect.Lasts.UntilEnded,
            ActiveEffect.RunsOut(ALLY, 12, atItsTurnEnd = true),
        )
        val expected = listOf(
            aSaveAgainstTheBreath(12), DndEvent.EffectEnded(ALLY, breathing(STONE_BREATH), THE_RUIN),
            DndEvent.EffectAdded(ALLY, petrified), DndEvent.TurnAdvanced,
        )

        // When
        val actual = caughtByTheBreath(STONE_BREATH, round = 2).endingTheTurn(12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success at the end of its turn ends the restraint and leaves nothing worse`() {
        // Given
        val expected = listOf(
            aSaveAgainstTheBreath(13), DndEvent.EffectEnded(ALLY, breathing(STONE_BREATH), THE_RUIN), DndEvent.TurnAdvanced,
        )

        // When
        val actual = caughtByTheBreath(STONE_BREATH).endingTheTurn(13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second failure against the sleep breath leaves it unconscious for a minute, ended by damage or a shake`() {
        // Given
        val asleep = ActiveEffect(
            breathing(SLEEP_BREATH), THE_RUIN, ActiveEffect.What.Has(Condition.Unconscious), ActiveEffect.Lasts.UntilEnded,
            ActiveEffect.RunsOut(ALLY, 11, atItsTurnEnd = true), endsOnDamage = true, shaken = true,
        )
        val expected = listOf(
            aSaveAgainstTheBreath(5), DndEvent.EffectEnded(ALLY, breathing(SLEEP_BREATH), THE_RUIN),
            DndEvent.EffectAdded(ALLY, asleep), DndEvent.TurnAdvanced,
        )

        // When
        val actual = caughtByTheBreath(SLEEP_BREATH).endingTheTurn(5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralysis until the end of its next turn holds through that turn and ends with it, no save made`() {
        // Given
        val worseOff = worseOffFrom(NUMBING_BREATH)
        val expected = listOf(Condition.Paralyzed) to listOf(DndEvent.EffectEnded(ALLY, breathing(NUMBING_BREATH), THE_RUIN), DndEvent.TurnAdvanced)

        // When
        val actual = worseOff.conditionsOfTheCompanion() to worseOff.endingTheTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature already petrified by the breath is not restrained by it besides`() {
        // Given
        val petrified = worseOffFrom(STONE_BREATH).atTurnOf(THE_RUIN, round = 3)
        val expected = listOf(DndEvent.BudgetSpent(THE_RUIN, Actor.Budget.Part.Action), aSaveAgainstTheBreath(5))

        // When
        val actual = petrified.ruinedBy(STONE_BREATH, ALLY, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature petrified by one breather is restrained by the breath of another`() {
        // Given
        val petrified = worseOffFrom(STONE_BREATH)
        val another = fighter(ActorId("another"), Actor.Side.Enemy, hp = 30, statBlock = A_BREATHER_OF_STONE)
        val save = checkNotNull(another.saveActionOf(KnownAction.Id.Printed(STONE_BREATH), ARENA_RULEBOOK)).save
        val expected = listOf(ActorId("another") to Condition.Restrained)

        // When
        val actual = petrified.leftBy(another, STONE_BREATH, save, ALLY, ARENA_RULEBOOK).first.values.flatten()
            .filterIsInstance<DndEvent.EffectAdded>().map { it.effect.caster to (it.effect.what as? ActiveEffect.What.Has)?.condition }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature paralyzed by another of the breather's actions takes the numbing breath's first condition`() {
        // Given
        val paralyzed = ActiveEffect(breathing(BINDING_BREATH), THE_RUIN, ActiveEffect.What.Has(Condition.Paralyzed), ActiveEffect.Lasts.UntilEnded)
        val held = theBreathing().afterAll(listOf(DndEvent.EffectAdded(ALLY, paralyzed)))
        val expected = listOf(Condition.Paralyzed, Condition.Incapacitated)

        // When
        val actual = held.afterAll(held.ruinedBy(NUMBING_BREATH, ALLY, 5)).conditionsOfTheCompanion()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a petrified creature stays so through its last turn of the minute and is free as that turn ends`() {
        // Given
        val petrified = worseOffFrom(STONE_BREATH)
        val expected = listOf(listOf(Condition.Petrified), emptyList())

        // When
        val actual = listOf(10, 11).map { round ->
            petrified.atTurnOf(ALLY, round).let { it.afterAll(it.endingTheTurn()) }.conditionsOfTheCompanion()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second failure once the breather is gone from the fight ends the restraint and leaves nothing`() {
        // Given
        val caught = caughtByTheBreath(STONE_BREATH)
        val alone = DndState(caught.actors.values.filter { it.id != THE_RUIN }, caught.gold, combat = caught.combat)
        val expected = listOf(
            aSaveAgainstTheBreath(5), DndEvent.EffectEnded(ALLY, breathing(STONE_BREATH), THE_RUIN),
        )

        // When
        val actual = alone.savedAgain(alone.actors.getValue(ALLY), ARENA_RULEBOOK, ScriptedDice(listOf(5)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a worse condition of two hours lingers past the fight for both, one of a minute ends with it`() {
        // Given
        val expected = listOf(ActiveEffect.Lingers.Hours(2), null)

        // When
        val actual = listOf(BINDING_BREATH, STONE_BREATH).map { place ->
            worseOffFrom(place).actors.getValue(ALLY).effects.single { it.what == ActiveEffect.What.Has(Condition.Petrified) }.lingers
        }

        // Then
        assertEquals(expected, actual)
    }
}
