package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Rage's duration: it lasts until the end of the barbarian's next turn, and on that turn an attack roll against a foe or
// a save forced on one extends it to the end of the next; otherwise it ends as that turn ends. The barbarian beside a
// goblin on its own turn in the third round, the goblin's turn next.

private val PLAYER = ActorId.PLAYER

private val TAKEN_THIS_TURN = raged(103)

private val DUE_TO_END = raged(103, ActiveEffect.Lasts.UntilCastersTurnEnds)

private val EXTENDED = Occurrence.Own(DndEvent.EffectExtended(PLAYER, RAGE_SOURCE))

private val STEADY = ActiveEffect.Source.of("feature:srd52:feature/steady-aim:0")

private val Occurrence<DndEvent>.isAnExtension: Boolean
    get() = this is Occurrence.Own && event is DndEvent.EffectExtended

private fun theBarbarianRaging(rage: List<ActiveEffect>) = aGoblinBesideTheBarbarian(aBarbarian(*rage.toTypedArray())).inRound(3)

/** How long each of Rage's changes on the barbarian lasts, with the rest of its effects left out. */
private fun DndState.rageLasting(): List<ActiveEffect.Lasts> =
    actors.getValue(PLAYER).effects.filter { it.source == RAGE_SOURCE }.map { it.lasts }

/** What the barbarian's longsword swing at the goblin does, its d20 showing 15. */
private fun DndState.swung() = running(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), ScriptedDice(listOf(15))).events

/** What the barbarian's [tactic] against the goblin does, the goblin's d20s showing 4. */
private fun DndState.tried(tactic: TurnChoice) = TACTIC_RULES.runFrame(DndFrame.TakeAction(PLAYER, tactic), this, ScriptedDice(listOf(4, 4))).events

class RageDurationTest {
    @Test
    fun `a rage taken this turn lasts past the end of the barbarian's turn`() {
        // Given
        val expected = TAKEN_THIS_TURN.map { it.lasts }

        // When
        val actual = theBarbarianRaging(TAKEN_THIS_TURN).apply(DndEvent.TurnAdvanced).rageLasting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rage taken last turn lasts until the end of this one as it starts`() {
        // Given
        val goblinsTurn = theBarbarianRaging(TAKEN_THIS_TURN).apply(DndEvent.TurnAdvanced)
        val expected = DUE_TO_END.map { it.lasts }

        // When
        val actual = goblinsTurn.apply(DndEvent.TurnAdvanced).rageLasting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rage not extended ends as the barbarian's turn ends`() {
        // Given
        val expected = emptyList<ActiveEffect.Lasts>()

        // When
        val actual = theBarbarianRaging(DUE_TO_END).apply(DndEvent.TurnAdvanced).rageLasting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll at the goblin extends a rage due to end, after the roll`() {
        // Given
        val expected = EXTENDED

        // When
        val actual = theBarbarianRaging(DUE_TO_END).swung()[1]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rage extended by an attack lasts past the end of the turn`() {
        // Given
        val raging = theBarbarianRaging(DUE_TO_END)
        val expected = TAKEN_THIS_TURN.map { it.lasts }

        // When
        val actual = raging.after(raging.swung()).apply(DndEvent.TurnAdvanced).rageLasting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll extends nothing while the rage lasts past this turn`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theBarbarianRaging(TAKEN_THIS_TURN).swung().filter { it == EXTENDED }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll extends nothing the barbarian keeps up otherwise`() {
        // Given
        val steadied = ActiveEffect(STEADY, PLAYER, ActiveEffect.What.Changes(Modifier.CannotMove), ActiveEffect.Lasts.UntilCastersTurnEnds)
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theBarbarianRaging(listOf(steadied)).swung().filter { it.isAnExtension }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll extends no rage another creature keeps up on the barbarian`() {
        // Given
        val othersRage = DUE_TO_END.map { it.copy(caster = ActorId("c1")) }
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theBarbarianRaging(othersRage).swung().filter { it.isAnExtension }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extending a rage leaves another source due to end`() {
        // Given
        val other = DUE_TO_END.map { it.copy(source = STEADY) }
        val raging = theBarbarianRaging(other + DUE_TO_END)
        val expected = other.map { it.lasts }

        // When
        val actual = raging.apply(EXTENDED.event).actors.getValue(PLAYER).effects.filter { it.source == STEADY }.map { it.lasts }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extending a rage leaves the same rage another creature keeps up due to end`() {
        // Given
        val othersRage = DUE_TO_END.map { it.copy(caster = ActorId("c1")) }
        val raging = theBarbarianRaging(othersRage + DUE_TO_END)
        val expected = othersRage.map { it.lasts }

        // When
        val actual = raging.apply(EXTENDED.event).actors.getValue(PLAYER).effects.filter { it.caster != PLAYER }.map { it.lasts }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm barbarian's attack roll extends nothing`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theBarbarianRaging(emptyList()).swung().filter { it == EXTENDED }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll at an ally extends nothing`() {
        // Given
        val raging = anArena(aBarbarian(*DUE_TO_END.toTypedArray()) to Square(5, 5), aCompanion(ActorId("c1"), SRD_CLERIC) to Square(5, 4))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = raging.inRound(3).running(DndFrame.AttackRoll(PLAYER, LONGSWORD, ActorId("c1")), ScriptedDice(listOf(15))).events
            .filter { it == EXTENDED }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple's save forced on the goblin extends a rage due to end`() {
        // Given
        val expected = listOf(EXTENDED)

        // When
        val actual = theBarbarianRaging(DUE_TO_END).tried(TurnChoice.Grapple(GOBLIN, Dc.of(13))).filter { it == EXTENDED }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save forced on the goblin by what the barbarian deals extends a rage due to end, after the save`() {
        // Given
        val raging = theBarbarianRaging(DUE_TO_END)
        val barbarian = raging.actors.getValue(PLAYER)
        val fire = mapOf(DamageType.Fire to 6)
        val expected = EXTENDED

        // When
        val actual = raging.savedAgainst(
            barbarian, Ability.Dexterity, fire, SavedDamage.Half, GOBLIN, SRD_RULEBOOK, ScriptedDice(listOf(4)),
        )[1]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shove's save forced on the goblin extends a rage due to end`() {
        // Given
        val expected = listOf(EXTENDED)

        // When
        val actual = theBarbarianRaging(DUE_TO_END).tried(TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(13)))
            .filter { it == EXTENDED }

        // Then
        assertEquals(expected, actual)
    }
}
