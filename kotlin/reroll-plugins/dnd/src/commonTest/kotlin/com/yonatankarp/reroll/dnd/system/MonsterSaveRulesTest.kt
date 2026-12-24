package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A save action's damage tests a foe's Concentration as any damage does, a spell among a stat block's save actions is
// not made while the monster is barred from spells, and only a monster of the enemies forces a save (SaverFixture). The
// saver on 5,1, its turn, and the fighter 20 feet south on 5,5.

private val SAVER = ActorId("saver")
private val PLAYER = ActorId.PLAYER
private val LASH = Option.Id("monster:1|player")
private val SPARK = Option.Id("monster:2|player")

private val BARRED = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded,
)

private fun aSaver(statBlock: com.yonatankarp.reroll.kernel.content.ContentId = A_SAVER, barred: Boolean = false) =
    fighter(SAVER, Actor.Side.Enemy, hp = 30, statBlock = statBlock, effects = if (barred) listOf(BARRED) else emptyList())

private fun theConcentratingFighter() = thePlayer(SRD_FIGHTER).copy(concentratingOn = BLESSING)

private fun DndState.answering(answer: Option.Id, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events

private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

// Whether [events] hold a Constitution save against [dc] made by [actor].
private fun List<Occurrence<DndEvent>>.concentrationSaveAt(actor: ActorId, dc: Int): Boolean = any {
    val rolled = (it as? Occurrence.Own)?.event as? DndEvent.RollReported
    rolled?.actor == actor && rolled.against == DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(dc))
}

class MonsterSaveRulesTest {
    @Test
    fun `a failed save's damage makes a concentrating foe save to keep its concentration`() {
        // Given: 2d6 of 3 and 4, a Wisdom save of 2, then the Constitution save of 15 against DC 10
        val expected = true

        // When
        val events = anArena(aSaver() to Square(5, 1), theConcentratingFighter() to Square(5, 5)).answering(LASH, 3, 4, 2, 15)
        val actual = events.concentrationSaveAt(PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a successful save that takes no damage tests no concentration`() {
        // Given: the Spark's 2d6 and 1d6, a Dexterity save of 20, none on a success
        val expected = false

        // When
        val events = anArena(aSaver() to Square(5, 1), theConcentratingFighter() to Square(5, 5)).answering(SPARK, 3, 4, 5, 20, 15)
        val actual = events.concentrationSaveAt(PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's save damage makes a concentrating creature save to keep its concentration first`() {
        // Given
        val wizard = aThunderingWizard()
        val state = anArena(wizard to Square(5, 5), aGoblin().copy(concentratingOn = BLESSING) to Square(5, 4))
        val expected = Next.Run(DndFrame.ConcentrationSave(GOBLIN, Dc.of(10)))

        // When
        val actual = state.savedAgainst(
            wizard, Ability.Constitution, mapOf(DamageType.Thunder to 8), SavedDamage.Half, GOBLIN, ARENA_RULEBOOK,
            ScriptedDice(listOf(2)), THUNDERWAVE.id,
        ).next.firstOrNull()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action that is a spell is not offered while the monster is barred from spells`() {
        // Given: the Spark is no spell
        val expected = listOf("monster:2|player")

        // When
        val actual = anArena(aSaver(A_SPELL_SAVER, barred = true) to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5)).offered()
            .filter { it != "monster:0|player" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action that is no spell is still offered while the monster is barred from spells`() {
        // Given
        val expected = listOf("monster:1|player", "monster:2|player")

        // When
        val actual = anArena(aSaver(barred = true) to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5)).offered()
            .filter { it != "monster:0|player" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block on the party's side is offered no save action`() {
        // Given: a saver fighting for the party, the goblin 20 feet away
        val partySaver = fighter(SAVER, Actor.Side.Party, hp = 30, statBlock = A_SAVER).copy(build = null)
        val state = anArena(partySaver to Square(5, 1), aGoblin() to Square(5, 5))
        val expected = emptyList<TurnChoice.Use>()

        // When
        val actual = state.actors.getValue(SAVER).saveActions(state, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
